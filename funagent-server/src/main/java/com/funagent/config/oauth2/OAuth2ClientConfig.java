package com.funagent.config.oauth2;

import org.apache.http.impl.client.HttpClients;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.security.oauth2.client.endpoint.DefaultAuthorizationCodeTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.web.client.RestTemplate;

/**
 * OAuth2 client beans for SSO code-for-token exchange (used by DeveloperAuthService when handling OIDC callback).
 */
@Configuration
public class OAuth2ClientConfig {

    @Bean
    public OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> authorizationCodeTokenResponseClient() {
        DefaultAuthorizationCodeTokenResponseClient client = new DefaultAuthorizationCodeTokenResponseClient();
        client.setRequestEntityConverter(new BasicAndPostClientSecretTokenRequestEntityConverter());
        // Apache HttpClient：4xx 时仍能稳定读取响应体；JDK HttpURLConnection 在 errorStream 为空时会抛 IOException，导致无法记录错误页
        HttpComponentsClientHttpRequestFactory requestFactory = new HttpComponentsClientHttpRequestFactory();
        requestFactory.setHttpClient(HttpClients.createDefault());
        RestTemplate restTemplate = new RestTemplate(requestFactory);
        // 请求日志与响应缓冲合并为单个拦截器，避免双拦截器与 InterceptingClientHttpRequest 链的交互问题
        restTemplate.getInterceptors().add(new TokenExchangeResponseBodyCaptureInterceptor());
        client.setRestOperations(restTemplate);
        return new LoggingOAuth2AuthorizationCodeTokenResponseClient(client);
    }
}
