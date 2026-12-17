package com.funagent.dto.params.authconfig;

import org.springframework.util.StringUtils;

import javax.validation.ConstraintValidator;
import javax.validation.ConstraintValidatorContext;

/**
 * 校验 UpdateAuthConfigParam：当 useSso=true 且协议为 OIDC 时，OIDC 必填项为 client-id、authorization-uri、token-uri、scope、redirect-uri、client_secret；x509 为可选。
 */
public class ValidAuthConfigWhenSsoValidator implements ConstraintValidator<ValidAuthConfigWhenSso, UpdateAuthConfigParam> {

    @Override
    public boolean isValid(UpdateAuthConfigParam param, ConstraintValidatorContext context) {
        if (param == null || !Boolean.TRUE.equals(param.getUseSso())) {
            return true;
        }
        boolean isOidc = "OIDC".equalsIgnoreCase(param.getSsoProtocolType());
        if (!isOidc) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        boolean valid = true;
        if (!StringUtils.hasText(param.getClientId())) {
            context.buildConstraintViolationWithTemplate("启用 SSO 时 OIDC client-id 必填")
                    .addPropertyNode("clientId").addConstraintViolation();
            valid = false;
        }
        if (!StringUtils.hasText(param.getAuthorizationUri())) {
            context.buildConstraintViolationWithTemplate("启用 SSO 时 OIDC authorization-uri 必填")
                    .addPropertyNode("authorizationUri").addConstraintViolation();
            valid = false;
        }
        if (!StringUtils.hasText(param.getTokenUri())) {
            context.buildConstraintViolationWithTemplate("启用 SSO 时 OIDC token-uri 必填")
                    .addPropertyNode("tokenUri").addConstraintViolation();
            valid = false;
        }
        if (!StringUtils.hasText(param.getScope())) {
            context.buildConstraintViolationWithTemplate("启用 SSO 时 OIDC scope 必填（至少含 openid）")
                    .addPropertyNode("scope").addConstraintViolation();
            valid = false;
        }
        if (!StringUtils.hasText(param.getRedirectUri())) {
            context.buildConstraintViolationWithTemplate("启用 SSO 时 OIDC redirect-uri（登录后跳转 URL）必填")
                    .addPropertyNode("redirectUri").addConstraintViolation();
            valid = false;
        }
        if (!StringUtils.hasText(param.getClientSecret())) {
            context.buildConstraintViolationWithTemplate("启用 SSO 时 OIDC client_secret 必填")
                    .addPropertyNode("clientSecret").addConstraintViolation();
            valid = false;
        }
        return valid;
    }
}
