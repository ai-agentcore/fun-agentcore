package com.funagent.core.wecom;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.KeyManagementException;
import java.security.NoSuchAlgorithmException;
import java.security.cert.X509Certificate;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.conn.ssl.NoopHostnameVerifier;
import org.apache.http.conn.ssl.SSLConnectionSocketFactory;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;

/**
 * 企业微信 API 调用封装，负责获取 access_token 和用户信息。
 */
@Slf4j
public class WecomApiClient {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final String GET_TOKEN_URL =
            "https://qyapi.weixin.qq.com/cgi-bin/gettoken?corpid=%s&corpsecret=%s";

    private static final String GET_USER_INFO_URL =
            "https://qyapi.weixin.qq.com/cgi-bin/auth/getuserinfo?access_token=%s&code=%s";

    private static final String GET_USER_DETAIL_URL =
            "https://qyapi.weixin.qq.com/cgi-bin/user/get?access_token=%s&userid=%s";

    private WecomApiClient() {
    }

    /** Result of {@link #fetchAccessToken(String, String)} including {@code expires_in} from WeCom. */
    public static final class AccessTokenResult {
        private final String accessToken;
        private final int expiresInSeconds;

        public AccessTokenResult(String accessToken, int expiresInSeconds) {
            this.accessToken = accessToken;
            this.expiresInSeconds = expiresInSeconds;
        }

        public String getAccessToken() {
            return accessToken;
        }

        public int getExpiresInSeconds() {
            return expiresInSeconds;
        }
    }

    /**
     * 使用 corpId 和 secret 获取企业微信 access_token 及过期时间。
     */
    public static AccessTokenResult fetchAccessToken(String corpId, String secret) {
        String url = String.format(GET_TOKEN_URL, corpId, secret);
        JsonNode root = httpGet(url);
        int errCode = root.path("errcode").asInt(-1);
        if (errCode != 0) {
            String errMsg = root.path("errmsg").asText("unknown error");
            log.error("企业微信获取 access_token 失败: errcode={}, errmsg={}", errCode, errMsg);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "企业微信获取 access_token 失败: " + errMsg);
        }
        int expiresIn = root.path("expires_in").asInt(7200);
        return new AccessTokenResult(root.path("access_token").asText(), expiresIn);
    }

    /**
     * 使用 corpId 和 secret 获取企业微信 access_token。
     */
    public static String getAccessToken(String corpId, String secret) {
        return fetchAccessToken(corpId, secret).getAccessToken();
    }

    /**
     * 使用 access_token 和授权 code 获取企业微信用户身份（UserId）。
     *
     * @return WecomUserIdentity 包含 userId 和 openId
     */
    public static WecomUserIdentity getUserIdentity(String accessToken, String code) {
        String url = String.format(GET_USER_INFO_URL, accessToken, code);
        JsonNode root = httpGet(url);
        int errCode = root.path("errcode").asInt(-1);
        if (errCode != 0) {
            String errMsg = root.path("errmsg").asText("unknown error");
            log.error("企业微信获取用户身份失败: accessToken={}, code={}, errcode={}, errmsg={}", accessToken, code, errCode, errMsg);
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "企业微信登录失败: " + errMsg);
        }
        log.info("企业微信 getuserinfo 响应: {}", root);
        String userId = root.path("userid").asText(null);
        String openId = root.path("openid").asText(null);
        if (userId == null && openId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "企业微信返回的用户信息为空");
        }
        return new WecomUserIdentity(userId, openId);
    }

    /**
     * 使用 access_token 和 userId 获取企业微信用户详细信息（姓名、邮箱、头像等）。
     *
     * @return WecomUserDetail 包含用户详细信息
     */
    public static WecomUserDetail getUserDetail(String accessToken, String userId) {
        String url = String.format(GET_USER_DETAIL_URL, accessToken, userId);
        JsonNode root = httpGet(url);
        int errCode = root.path("errcode").asInt(-1);
        if (errCode != 0) {
            String errMsg = root.path("errmsg").asText("unknown error");
            log.warn("企业微信获取用户详情失败: errcode={}, errmsg={}, userId={}", errCode, errMsg, userId);
            return new WecomUserDetail(userId, userId, null, null);
        }
        String name = root.path("name").asText(userId);
        String email = root.path("email").asText(null);
        String biz_mail = root.path("biz_mail").asText(null);
        String avatar = root.path("avatar").asText(null);
        String effectiveEmail = (email != null && !email.isEmpty()) ? email : biz_mail;
        return new WecomUserDetail(userId, name, effectiveEmail, avatar);
    }

    private static JsonNode httpGet(String url) {
        try (CloseableHttpClient client = createTrustAllHttpClient()) {
            HttpGet request = new HttpGet(url);
            try (CloseableHttpResponse response = client.execute(request)) {
                String body = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                return MAPPER.readTree(body);
            }
        } catch (IOException e) {
            log.error("企业微信 API 调用失败: url={}", url, e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "企业微信 API 调用失败: " + e.getMessage());
        }
    }

    /**
     * 创建信任所有证书的 HttpClient，解决公司网络代理/MITM 导致的 SSL 证书校验失败问题。
     */
    private static CloseableHttpClient createTrustAllHttpClient() {
        try {
            TrustManager[] trustAllCerts = new TrustManager[]{
                    new X509TrustManager() {
                        @Override
                        public X509Certificate[] getAcceptedIssuers() {
                            return new X509Certificate[0];
                        }

                        @Override
                        public void checkClientTrusted(X509Certificate[] certs, String authType) {
                            // trust all
                        }

                        @Override
                        public void checkServerTrusted(X509Certificate[] certs, String authType) {
                            // trust all
                        }
                    }
            };
            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, trustAllCerts, new java.security.SecureRandom());
            SSLConnectionSocketFactory sslSocketFactory = new SSLConnectionSocketFactory(
                    sslContext, NoopHostnameVerifier.INSTANCE);
            return HttpClients.custom()
                    .setSSLSocketFactory(sslSocketFactory)
                    .build();
        } catch (NoSuchAlgorithmException | KeyManagementException e) {
            log.warn("创建信任所有证书的 HttpClient 失败，降级使用默认客户端", e);
            return HttpClients.createDefault();
        }
    }
}
