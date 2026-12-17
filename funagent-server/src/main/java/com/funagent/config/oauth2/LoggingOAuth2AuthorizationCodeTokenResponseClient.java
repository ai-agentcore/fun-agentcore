package com.funagent.config.oauth2;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;

/**
 * Wraps the default authorization-code token client: on failure, logs buffered token-endpoint body
 * (UTF-8 and GBK preview) so HTML / GBK error pages from IdP or proxies are visible in logs.
 */
@Slf4j
@RequiredArgsConstructor
class LoggingOAuth2AuthorizationCodeTokenResponseClient
        implements OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> {

    private static final int MAX_LOG_BODY_CHARS = 16384;

    private final OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> delegate;

    @Override
    public OAuth2AccessTokenResponse getTokenResponse(OAuth2AuthorizationCodeGrantRequest authorizationGrantRequest) {
        try {
            return delegate.getTokenResponse(authorizationGrantRequest);
        } catch (Exception e) {
            logCapturedFailure(e);
            throw e;
        }
        // 成功时保留 TokenExchangeResponseCaptureHolder，供 DeveloperAuthServiceImpl 从原始响应兜底解析 id_token
    }

    private void logCapturedFailure(Exception e) {
        TokenExchangeResponseCaptureHolder.Captured captured = TokenExchangeResponseCaptureHolder.get();
        if (captured == null) {
            return;
        }
        String exMsg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
        String ct = captured.contentType != null ? captured.contentType : "(none)";
        if (captured.bodyReadFailureMessage != null) {
            log.warn(
                    "SSO 用 code 换 token 失败，无法读取 IdP 响应体（常见于 JDK HttpURLConnection 在 4xx 且 errorStream 为空）。"
                            + " HTTP 状态: {}，Content-Type: {}，读 body 异常: {}，换 token 异常: {}",
                    captured.rawStatusCode,
                    ct,
                    captured.bodyReadFailureMessage,
                    exMsg);
            return;
        }
        if (captured.body.length == 0) {
            log.warn(
                    "SSO 用 code 换 token 失败，IdP 返回空响应体。HTTP 状态: {}，Content-Type: {}，异常: {}",
                    captured.rawStatusCode,
                    ct,
                    exMsg);
            return;
        }
        String preview = buildBodyPreview(captured.body);
        log.warn(
                "SSO 用 code 换 token 失败，IdP token 响应无法按 OAuth2 JSON 解析。HTTP 状态: {}，Content-Type: {}，"
                        + "异常: {}，响应体预览:\n{}",
                captured.rawStatusCode,
                ct,
                exMsg,
                preview);
    }

    static String buildBodyPreview(byte[] raw) {
        if (raw.length == 0) {
            return "(empty body)";
        }
        int maxBytes = Math.min(raw.length, MAX_LOG_BODY_CHARS);
        byte[] slice = raw.length > maxBytes ? Arrays.copyOf(raw, maxBytes) : raw;
        String utf8 = new String(slice, StandardCharsets.UTF_8);
        boolean utf8Suspicious = utf8.indexOf('\uFFFD') >= 0;
        StringBuilder sb = new StringBuilder();
        if (!utf8Suspicious) {
            sb.append("[UTF-8]\n").append(utf8);
        } else {
            sb.append("[UTF-8 含替换字符，可能为 GBK/GB2312 等非 UTF-8 错误页]\n");
            sb.append(utf8).append('\n');
            try {
                String gbk = new String(slice, Charset.forName("GBK"));
                sb.append("[GBK 解码]\n").append(gbk);
            } catch (Exception ex) {
                sb.append("[GBK 解码失败] ");
                sb.append(ex.getMessage());
            }
        }
        if (raw.length > maxBytes) {
            sb.append("\n... 已截断，总长度 ").append(raw.length).append(" 字节");
        }
        return sb.toString();
    }
}
