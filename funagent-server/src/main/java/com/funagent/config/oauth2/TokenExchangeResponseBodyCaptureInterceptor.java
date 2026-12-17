package com.funagent.config.oauth2;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.StreamUtils;
import org.springframework.util.StringUtils;

/**
 * 单拦截器：先打 SSO token 请求日志，再发起请求并缓冲响应体供解析与失败排查。
 * 避免多个 {@link ClientHttpRequestInterceptor} 与 Spring {@code InterceptingClientHttpRequest} 链叠加带来的异常行为。
 * <p>日志中对 {@code Authorization}（Basic/Bearer）、表单与 query 中的 {@code client_id}/{@code client_secret} 做脱敏；
 * {@code code}（authorization code）不脱敏，便于排查换 token 问题。
 */
@Slf4j
class TokenExchangeResponseBodyCaptureInterceptor implements ClientHttpRequestInterceptor {

    /** application/x-www-form-urlencoded 或 query 中的敏感参数名（大小写不敏感）。 */
    private static final Pattern SENSITIVE_CLIENT_PARAMS =
            Pattern.compile("(?i)(^|[&])(client_id|client_secret)=([^&]*)");

    @Override
    public ClientHttpResponse intercept(
            HttpRequest request, byte[] body, ClientHttpRequestExecution execution) throws IOException {
        // 避免线程复用残留上一次换 token 的缓冲；成功换 token 后需保留 body 供业务解析 id_token，由 handleOidcCallback finally 再清理
        TokenExchangeResponseCaptureHolder.clear();
        String rawQuery = request.getURI().getRawQuery();
        log.info(
                "SSO token 请求 | method={} | url={} | query={} | headers={} | body={}",
                request.getMethod(),
                uriForLog(request.getURI()),
                rawQuery != null ? maskSensitiveClientParams(rawQuery) : "(none)",
                formatHeaders(request.getHeaders()),
                formatBody(request.getHeaders().getContentType(), body));
        ClientHttpResponse response = execution.execute(request, body);
        HttpHeaders headers = response.getHeaders();
        String contentType = headers.getFirst(HttpHeaders.CONTENT_TYPE);
        int rawStatus = response.getRawStatusCode();
        byte[] responseBody;
        String bodyReadFailureMessage = null;
        try {
            responseBody = StreamUtils.copyToByteArray(response.getBody());
        } catch (IOException ex) {
            responseBody = new byte[0];
            bodyReadFailureMessage = ex.getMessage();
        }
        TokenExchangeResponseCaptureHolder.set(
                new TokenExchangeResponseCaptureHolder.Captured(
                        rawStatus, contentType, responseBody, bodyReadFailureMessage));
        return new BufferedBodyClientHttpResponse(response, responseBody);
    }

    static String formatHeaders(HttpHeaders headers) {
        List<String> parts = new ArrayList<>();
        for (String name : headers.keySet()) {
            if (!StringUtils.hasText(name)) {
                continue;
            }
            for (String value : headers.get(name)) {
                String safe =
                        HttpHeaders.AUTHORIZATION.equalsIgnoreCase(name)
                                ? maskAuthorizationForLog(value)
                                : (value != null ? value : "");
                parts.add(name + "=" + safe);
            }
        }
        return parts.isEmpty() ? "(none)" : String.join("; ", parts);
    }

    static String formatBody(MediaType contentType, byte[] body) {
        if (body == null || body.length == 0) {
            return "(empty)";
        }
        boolean form =
                contentType != null
                        && MediaType.APPLICATION_FORM_URLENCODED.includes(contentType);
        if (!form) {
            return "(non-form, " + body.length + " bytes)";
        }
        return maskSensitiveClientParams(new String(body, StandardCharsets.UTF_8));
    }

    /** 日志用：Basic/Bearer 凭据整体脱敏（Basic 内含 client_id:client_secret 的 Base64）。 */
    static String maskAuthorizationForLog(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        String v = value.trim();
        if (v.length() >= 6 && v.regionMatches(true, 0, "Basic ", 0, 6)) {
            return "Basic ***";
        }
        if (v.length() >= 7 && v.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return "Bearer ***";
        }
        return "***";
    }

    static String maskSensitiveClientParams(String queryOrForm) {
        if (!StringUtils.hasText(queryOrForm)) {
            return queryOrForm;
        }
        return SENSITIVE_CLIENT_PARAMS.matcher(queryOrForm).replaceAll("$1$2=***");
    }

    /** 日志用：URI 若带 query，与独立 query 字段一致地对 client 参数脱敏。 */
    static String uriForLog(URI uri) {
        if (uri == null) {
            return "";
        }
        String rawQuery = uri.getRawQuery();
        if (rawQuery == null) {
            return uri.toString();
        }
        String masked = maskSensitiveClientParams(rawQuery);
        try {
            return new URI(
                            uri.getScheme(),
                            uri.getAuthority(),
                            uri.getPath(),
                            masked,
                            uri.getFragment())
                    .toString();
        } catch (URISyntaxException e) {
            return uri.getScheme() + "://" + uri.getAuthority() + uri.getPath() + "?" + masked;
        }
    }

    /**
     * Replays the buffered body; delegates status/headers/close to the original response.
     */
    private static final class BufferedBodyClientHttpResponse implements ClientHttpResponse {

        private final ClientHttpResponse delegate;
        private final byte[] bodyBytes;

        BufferedBodyClientHttpResponse(ClientHttpResponse delegate, byte[] bodyBytes) {
            this.delegate = delegate;
            this.bodyBytes = bodyBytes;
        }

        @Override
        public HttpStatus getStatusCode() throws IOException {
            return delegate.getStatusCode();
        }

        @Override
        public int getRawStatusCode() throws IOException {
            return delegate.getRawStatusCode();
        }

        @Override
        public String getStatusText() throws IOException {
            return delegate.getStatusText();
        }

        @Override
        public void close() {
            delegate.close();
        }

        @Override
        public HttpHeaders getHeaders() {
            return delegate.getHeaders();
        }

        @Override
        public InputStream getBody() {
            return new ByteArrayInputStream(bodyBytes);
        }
    }
}
