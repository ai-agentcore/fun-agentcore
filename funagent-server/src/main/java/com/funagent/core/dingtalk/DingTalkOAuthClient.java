package com.funagent.core.dingtalk;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

/**
 * 钉钉 OAuth：authorization_code 换 userAccessToken，GET /v1.0/contact/users/me 拉资料。
 *
 * <p>与阿里云 Tea SDK 调用同一组 HTTP 接口（api.dingtalk.com）。
 */
@Slf4j
public final class DingTalkOAuthClient {

    private static final String TOKEN_URL = "https://api.dingtalk.com/v1.0/oauth2/userAccessToken";
    private static final String USER_ME_URL = "https://api.dingtalk.com/v1.0/contact/users/me";
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final RestTemplate REST = new RestTemplate();

    private DingTalkOAuthClient() {}

    public static String exchangeCodeForUserAccessToken(String clientId, String clientSecret, String code) {
        if (!StringUtils.hasText(code)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "缺少 code 参数");
        }
        try {
            Map<String, String> body = new HashMap<>();
            body.put("clientId", clientId);
            body.put("clientSecret", clientSecret);
            body.put("code", code);
            body.put("grantType", "authorization_code");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            String jsonBody = MAPPER.writeValueAsString(body);
            ResponseEntity<String> resp =
                    REST.postForEntity(TOKEN_URL, new HttpEntity<>(jsonBody, headers), String.class);
            String raw = resp.getBody() != null ? resp.getBody() : "{}";
            JsonNode root = MAPPER.readTree(raw);
            String accessToken = root.path("accessToken").asText(null);
            if (!StringUtils.hasText(accessToken)) {
                accessToken = root.path("access_token").asText(null);
            }
            if (!StringUtils.hasText(accessToken)) {
                log.warn("DingTalk token exchange unexpected body: {}", raw);
                throw new BusinessException(ErrorCode.UNAUTHORIZED, "钉钉换取访问令牌失败：响应缺少 accessToken");
            }
            return accessToken;
        } catch (BusinessException e) {
            throw e;
        } catch (HttpStatusCodeException e) {
            String detail = formatDingTalkHttpError("钉钉换取访问令牌失败", e);
            log.warn("DingTalk token exchange HTTP {}: {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new BusinessException(ErrorCode.UNAUTHORIZED, detail);
        } catch (Exception e) {
            log.warn("DingTalk token exchange error", e);
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "钉钉换取访问令牌失败：" + e.getMessage());
        }
    }

    public static DingTalkUserProfile fetchCurrentUserProfile(String userAccessToken) {
        if (!StringUtils.hasText(userAccessToken)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "缺少 userAccessToken");
        }
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("x-acs-dingtalk-access-token", userAccessToken);
            ResponseEntity<String> resp =
                    REST.exchange(USER_ME_URL, HttpMethod.GET, new HttpEntity<>(headers), String.class);
            String raw = resp.getBody() != null ? resp.getBody() : "{}";
            JsonNode root = MAPPER.readTree(raw);
            JsonNode data = root.has("body") ? root.path("body") : root;
            return DingTalkUserProfile.builder()
                    .unionId(text(data, "unionId", "union_id"))
                    .openId(text(data, "openId", "open_id"))
                    .nick(text(data, "nick", "name"))
                    .mobile(text(data, "mobile", "telephone"))
                    .email(text(data, "email"))
                    .avatarUrl(text(data, "avatarUrl", "avatar_url"))
                    .build();
        } catch (BusinessException e) {
            throw e;
        } catch (HttpStatusCodeException e) {
            String detail = formatDingTalkHttpError("钉钉获取用户信息失败", e);
            log.warn("DingTalk user profile HTTP {}: {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new BusinessException(ErrorCode.UNAUTHORIZED, detail);
        } catch (Exception e) {
            log.warn("DingTalk user profile error", e);
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "钉钉获取用户信息失败：" + e.getMessage());
        }
    }

    /**
     * 将钉钉 OpenAPI 返回的 JSON（含 code、message、accessdenieddetail.requiredScopes）整理为前端可读文案。
     */
    private static String formatDingTalkHttpError(String prefix, HttpStatusCodeException e) {
        String parsed = parseDingTalkErrorBody(e.getResponseBodyAsString());
        if (StringUtils.hasText(parsed)) {
            return prefix + "：" + parsed;
        }
        return prefix + "（HTTP " + e.getStatusCode().value() + "）";
    }

    private static String parseDingTalkErrorBody(String body) {
        if (!StringUtils.hasText(body)) {
            return null;
        }
        try {
            JsonNode root = MAPPER.readTree(body);
            String message = root.path("message").asText(null);
            String code = root.path("code").asText(null);
            JsonNode denied = root.path("accessdenieddetail");
            StringBuilder sb = new StringBuilder();
            if (StringUtils.hasText(code)) {
                sb.append(code);
            }
            if (StringUtils.hasText(message)) {
                if (sb.length() > 0) {
                    sb.append(" — ");
                }
                sb.append(message);
            }
            if (denied.isObject()) {
                JsonNode scopes = denied.path("requiredScopes");
                if (scopes.isArray() && scopes.size() > 0) {
                    if (sb.length() > 0) {
                        sb.append("；");
                    }
                    sb.append("需在钉钉开放平台申请接口权限");
                    for (JsonNode s : scopes) {
                        if (s.isTextual()) {
                            sb.append(" ").append(s.asText());
                        }
                    }
                }
            }
            if (sb.length() == 0) {
                return null;
            }
            sb.append("。权限申请说明：https://open.dingtalk.com/document/orgapp-server/add-api-permission");
            return sb.toString();
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String text(JsonNode node, String... keys) {
        for (String k : keys) {
            String v = node.path(k).asText(null);
            if (StringUtils.hasText(v)) {
                return v.trim();
            }
        }
        return null;
    }
}
