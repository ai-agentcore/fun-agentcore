package com.funagent.config.oauth2;

import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.RequestEntity;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequestEntityConverter;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;

/**
 * 授权码换 token 时，在<strong>同一次</strong> HTTP 请求中同时携带：
 * <ul>
 *   <li>{@code client_secret_basic}：{@code Authorization: Basic}（client_id:client_secret）</li>
 *   <li>{@code client_secret_post}：表单中的 {@code client_id}、{@code client_secret}</li>
 * </ul>
 * 无需数据库配置、不重试；在 Spring 默认构造的请求上合并两种凭证。
 */
public class BasicAndPostClientSecretTokenRequestEntityConverter
        implements Converter<OAuth2AuthorizationCodeGrantRequest, RequestEntity<?>> {

    private final OAuth2AuthorizationCodeGrantRequestEntityConverter delegate =
            new OAuth2AuthorizationCodeGrantRequestEntityConverter();

    @Override
    public RequestEntity<?> convert(OAuth2AuthorizationCodeGrantRequest authorizationGrantRequest) {
        ClientRegistration registration = authorizationGrantRequest.getClientRegistration();
        RequestEntity<?> entity = delegate.convert(authorizationGrantRequest);
        String clientSecret = registration.getClientSecret();
        if (!StringUtils.hasText(clientSecret)) {
            return entity;
        }
        Object body = entity.getBody();
        if (!(body instanceof MultiValueMap)) {
            return entity;
        }
        @SuppressWarnings("unchecked")
        MultiValueMap<String, String> source = (MultiValueMap<String, String>) body;
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>(source);
        params.set("client_id", registration.getClientId());
        params.set("client_secret", clientSecret);
        HttpHeaders headers = new HttpHeaders();
        headers.putAll(entity.getHeaders());
        headers.setBasicAuth(registration.getClientId(), clientSecret);
        return new RequestEntity<>(params, headers, entity.getMethod(), entity.getUrl());
    }
}
