package com.funagent.client;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * 阿里云 ACS3-HMAC-SHA256 签名支持，用于 invoke 等 OpenAPI 调用时生成 Authorization 头。
 */
public final class AcsSignatureSupport {

    private static final String ALGORITHM = "ACS3-HMAC-SHA256";

    /**
     * 对请求进行签名并设置 Authorization 头。
     *
     * @param signatureRequest 规范请求（含 method、uri、host、headers、body、queryParam）
     * @param accessKeyId       AccessKey ID
     * @param accessKeySecret   AccessKey Secret
     * @param securityToken     STS Token，可为 null
     */
    public static void signRequest(SignatureRequest signatureRequest,
                                   String accessKeyId, String accessKeySecret, String securityToken) {
        try {
            Map<String, Object> processedQueryParams = new TreeMap<>();
            processObject(processedQueryParams, "", signatureRequest.getQueryParam());
            signatureRequest.getQueryParam().clear();
            signatureRequest.getQueryParam().putAll(processedQueryParams);

            String canonicalQueryString = buildCanonicalQueryString(signatureRequest.getQueryParam());
            String hashedRequestPayload = calculatePayloadHash(signatureRequest.getBody());
            signatureRequest.getHeaders().put("x-acs-content-sha256", hashedRequestPayload);

            if (securityToken != null && !securityToken.isEmpty()) {
                signatureRequest.getHeaders().put("x-acs-security-token", securityToken);
            }

            CanonicalHeadersResult canonicalHeadersResult = buildCanonicalHeaders(signatureRequest.getHeaders());

            String canonicalRequest = String.join("\n",
                    signatureRequest.getHttpMethod(),
                    signatureRequest.getCanonicalUri(),
                    canonicalQueryString,
                    canonicalHeadersResult.canonicalHeaders,
                    canonicalHeadersResult.signedHeaders,
                    hashedRequestPayload);

            String hashedCanonicalRequest = sha256Hex(canonicalRequest.getBytes(StandardCharsets.UTF_8));
            String stringToSign = ALGORITHM + "\n" + hashedCanonicalRequest;

            String signature = bytesToHex(
                    hmac256(accessKeySecret.getBytes(StandardCharsets.UTF_8), stringToSign));

            String authorization = String.format("%s Credential=%s,SignedHeaders=%s,Signature=%s",
                    ALGORITHM, accessKeyId, canonicalHeadersResult.signedHeaders, signature);
            signatureRequest.getHeaders().put("Authorization", authorization);
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate authorization", e);
        }
    }

    public static String percentCode(String str) {
        if (str == null) {
            return "";
        }
        try {
            return URLEncoder.encode(str, "UTF-8")
                    .replace("+", "%20")
                    .replace("*", "%2A")
                    .replace("%7E", "~");
        } catch (UnsupportedEncodingException e) {
            throw new RuntimeException("UTF-8 encoding not supported", e);
        }
    }

    private static String buildCanonicalQueryString(Map<String, Object> queryParams) {
        return queryParams.entrySet().stream()
                .map(entry -> percentCode(entry.getKey()) + "=" +
                        percentCode(String.valueOf(entry.getValue())))
                .collect(Collectors.joining("&"));
    }

    private static String calculatePayloadHash(byte[] body) throws Exception {
        if (body != null) {
            return sha256Hex(body);
        }
        return sha256Hex("".getBytes(StandardCharsets.UTF_8));
    }

    private static CanonicalHeadersResult buildCanonicalHeaders(Map<String, String> headers) {
        List<Map.Entry<String, String>> signedHeaders = headers.entrySet().stream()
                .filter(entry -> {
                    String key = entry.getKey().toLowerCase();
                    return key.startsWith("x-acs-") || "host".equals(key) || "content-type".equals(key);
                })
                .sorted(Map.Entry.comparingByKey())
                .collect(Collectors.toList());

        StringBuilder canonicalHeaders = new StringBuilder();
        StringBuilder signedHeadersString = new StringBuilder();

        for (Map.Entry<String, String> entry : signedHeaders) {
            String lowerKey = entry.getKey().toLowerCase();
            String value = entry.getValue().trim();
            canonicalHeaders.append(lowerKey).append(":").append(value).append("\n");
            signedHeadersString.append(lowerKey).append(";");
        }

        if (signedHeadersString.length() > 0) {
            signedHeadersString.setLength(signedHeadersString.length() - 1);
        }

        return new CanonicalHeadersResult(canonicalHeaders.toString(), signedHeadersString.toString());
    }

    private static void processObject(Map<String, Object> map, String key, Object value) {
        if (value == null) {
            return;
        }
        if (key == null) {
            key = "";
        }

        if (value instanceof List<?>) {
            List<?> list = (List<?>) value;
            for (int i = 0; i < list.size(); i++) {
                processObject(map, key + "." + (i + 1), list.get(i));
            }
        } else if (value instanceof Map<?, ?>) {
            Map<?, ?> subMap = (Map<?, ?>) value;
            for (Map.Entry<?, ?> entry : subMap.entrySet()) {
                processObject(map, key + "." + entry.getKey().toString(), entry.getValue());
            }
        } else {
            if (key.startsWith(".")) {
                key = key.substring(1);
            }
            if (value instanceof byte[]) {
                map.put(key, new String((byte[]) value, StandardCharsets.UTF_8));
            } else {
                map.put(key, String.valueOf(value));
            }
        }
    }

    private static byte[] hmac256(byte[] secretKey, String str) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        SecretKeySpec secretKeySpec = new SecretKeySpec(secretKey, mac.getAlgorithm());
        mac.init(secretKeySpec);
        return mac.doFinal(str.getBytes(StandardCharsets.UTF_8));
    }

    private static String sha256Hex(byte[] input) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] digest = md.digest(input);
        return bytesToHex(digest);
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b & 0xff));
        }
        return sb.toString();
    }

    private static class CanonicalHeadersResult {
        final String canonicalHeaders;
        final String signedHeaders;

        CanonicalHeadersResult(String canonicalHeaders, String signedHeaders) {
            this.canonicalHeaders = canonicalHeaders;
            this.signedHeaders = signedHeaders;
        }
    }

    /**
     * 签名用请求模型：HTTP 方法、路径、host、ACS 头、body、query 参数。
     */
    public static class SignatureRequest {
        private final String httpMethod;
        private final String canonicalUri;
        private final String host;
        private final Map<String, String> headers = new TreeMap<>();
        private byte[] body;
        private final Map<String, Object> queryParam = new TreeMap<>();

        public SignatureRequest(String httpMethod, String canonicalUri, String host,
                                String xAcsAction, String xAcsVersion) {
            this.httpMethod = httpMethod;
            this.canonicalUri = canonicalUri;
            this.host = host;
            this.headers.put("host", host);
            this.headers.put("x-acs-action", xAcsAction);
            this.headers.put("x-acs-version", xAcsVersion);
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'");
            sdf.setTimeZone(TimeZone.getTimeZone("GMT"));
            this.headers.put("x-acs-date", sdf.format(new Date()));
            this.headers.put("x-acs-signature-nonce", UUID.randomUUID().toString());
        }

        public String getHttpMethod() {
            return httpMethod;
        }

        public String getCanonicalUri() {
            return canonicalUri;
        }

        public String getHost() {
            return host;
        }

        public Map<String, String> getHeaders() {
            return headers;
        }

        public byte[] getBody() {
            return body;
        }

        public Map<String, Object> getQueryParam() {
            return queryParam;
        }

        public void setBody(byte[] body) {
            this.body = body;
        }

        public void setQueryParam(String key, Object value) {
            this.queryParam.put(key, value);
        }

        public void setHeader(String key, String value) {
            this.headers.put(key, value);
        }
    }
}
