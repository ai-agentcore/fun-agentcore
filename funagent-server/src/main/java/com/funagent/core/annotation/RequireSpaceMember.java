package com.funagent.core.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记在需要「用户空间成员」权限的接口方法上（list/get 等只读操作）。
 * 切面会从方法参数中解析 {@code @PathVariable("spaceId")} 并做权限校验，非成员将抛出 403 权限不足。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireSpaceMember {}
