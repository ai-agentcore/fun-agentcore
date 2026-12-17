package com.funagent.core.feishu;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.lark.oapi.core.utils.Jsons;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

/**
 * 飞书 OAuth：authorization_code 换 user_access_token，以及拉取用户资料。
 *
 * <p>Token 接口文档：{@code https://open.feishu.cn/open-apis/authen/v2/oauth/token}；user_info：{@code
 * https://open.feishu.cn/open-apis/authen/v1/user_info}。
 */
@Slf4j
public final class FeishuOAuthClient {

    private static final String TOKEN_URL = "https://open.feishu.cn/open-apis/authen/v2/oauth/token";
    private static final String USER_INFO_URL = "https://open.feishu.cn/open-apis/authen/v1/user_info";
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final RestTemplate REST = new RestTemplate();

    private FeishuOAuthClient() {}

    public static String exchangeCodeForUserAccessToken(
            String appId, String appSecret, String code, String redirectUri) {
        if (!StringUtils.hasText(code)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "缺少 code 参数");
        }
        try {
            Map<String, String> body = new HashMap<>();
            body.put("grant_type", "authorization_code");
            body.put("client_id", appId);
            body.put("client_secret", appSecret);
            body.put("code", code);
            body.put("redirect_uri", redirectUri);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            String jsonBody = Jsons.DEFAULT.toJson(body);
            ResponseEntity<String> resp =
                    REST.postForEntity(TOKEN_URL, new HttpEntity<>(jsonBody, headers), String.class);
            String raw = resp.getBody() != null ? resp.getBody() : "{}";
            JsonNode root = MAPPER.readTree(raw);
            int bizCode = root.path("code").asInt(-1);
            if (bizCode != 0) {
                log.warn("Feishu token exchange failed: code={}, body={}", bizCode, raw);
                throw new BusinessException(
                        ErrorCode.UNAUTHORIZED, "飞书换取访问令牌失败：" + root.path("msg").asText("unknown"));
            }
            String accessToken = root.path("access_token").asText(null);
            if (!StringUtils.hasText(accessToken)) {
                throw new BusinessException(ErrorCode.UNAUTHORIZED, "飞书响应缺少 access_token");
            }
            return accessToken;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Feishu token exchange error", e);
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "飞书换取访问令牌失败");
        }
    }

    public static FeishuUserProfile fetchUserProfile(String userAccessToken) {
        if (!StringUtils.hasText(userAccessToken)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "缺少 user_access_token");
        }
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(userAccessToken);
            ResponseEntity<String> resp =
                    REST.exchange(USER_INFO_URL, HttpMethod.GET, new HttpEntity<>(headers), String.class);
            String raw = resp.getBody() != null ? resp.getBody() : "{}";
            JsonNode root = MAPPER.readTree(raw);
            int bizCode = root.path("code").asInt(-1);
            if (bizCode != 0) {
                log.warn("Feishu user_info failed: code={}, body={}", bizCode, raw);
                throw new BusinessException(
                        ErrorCode.UNAUTHORIZED, "飞书获取用户信息失败：" + root.path("msg").asText("unknown"));
            }
            JsonNode data = root.path("data");
            return new FeishuUserProfile(
                    data.path("open_id").asText(null),
                    data.path("union_id").asText(null),
                    data.path("email").asText(null),
                    data.path("name").asText(null),
                    data.path("en_name").asText(null),
                    data.path("avatar_url").asText(null));
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Feishu user_info error", e);
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "飞书获取用户信息失败");
        }
    }
}
