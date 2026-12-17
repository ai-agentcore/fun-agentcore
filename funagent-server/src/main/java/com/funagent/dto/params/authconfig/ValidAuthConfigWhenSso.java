package com.funagent.dto.params.authconfig;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import javax.validation.Constraint;
import javax.validation.Payload;

/**
 * 当 useSso=true 时，OIDC 相关配置必填（与 DeveloperAuthController SSO/OIDC 流程一致）。
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Constraint(validatedBy = {ValidAuthConfigWhenSsoValidator.class, ValidSsoConfigWhenSsoValidator.class})
public @interface ValidAuthConfigWhenSso {

    String message() default "启用 SSO 时，OIDC 配置必填：授权端点、Token 端点、Entity ID(client_id)、X.509 证书、登录后跳转 URL、client_secret";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
