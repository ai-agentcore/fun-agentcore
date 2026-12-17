package com.funagent.controller.admin;

import com.funagent.core.annotation.AdminAuth;
import com.funagent.core.constant.CommonConstants;
import com.funagent.core.utils.TokenUtil;
import com.funagent.dto.params.admin.CreateAdministratorParam;
import com.funagent.dto.params.admin.ResetPasswordParam;
import com.funagent.dto.params.login.LoginParam;
import com.funagent.dto.result.admin.AdminResult;
import com.funagent.dto.result.common.AuthResult;
import com.funagent.service.AdministratorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Tag(name = "管理员管理", description = "管理员初始化、登录、修改密码等")
@RestController
@RequestMapping("/admins")
@RequiredArgsConstructor
@Validated
public class AdministratorController {

    private static final int COOKIE_MAX_AGE_SECONDS = 7 * 24 * 3600; // 7 days, will be capped by token expiry

    private final AdministratorService administratorService;

    @Operation(summary = "管理员登录", description = "登录成功后 token 写入 Cookie（auth_token），后续请求携带该 Cookie 即可鉴权。响应为统一包装：code、data（access_token/token_type/expires_in）、httpStatusCode、requestId、successResponse")
    @PostMapping("/login")
    public AuthResult login(
            @Valid @RequestBody LoginParam param,
            HttpServletResponse response) {
        AuthResult result = administratorService.login(param.getUsername(), param.getPassword());
        addAuthTokenCookie(response, result.getAccessToken(), result.getExpiresIn() != null ? result.getExpiresIn().intValue() : COOKIE_MAX_AGE_SECONDS);
        return result;
    }

    @Operation(summary = "管理员登出")
    @PostMapping("/logout")
    @AdminAuth
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        TokenUtil.revokeToken(request);
        clearAuthTokenCookie(response);
    }

    @Operation(summary = "检查是否需要初始化管理员")
    @GetMapping("/need-init")
    public Boolean needInit() {
        return administratorService.needInit();
    }

    @Operation(summary = "初始化管理员")
    @PostMapping("/init")
    public AdminResult initAdmin(@Valid @RequestBody CreateAdministratorParam param) {
        return administratorService.initAdmin(param.getUsername(), param.getPassword());
    }

    @Operation(summary = "管理员修改密码")
    @PatchMapping("/password")
    @AdminAuth
    public void resetPassword(@RequestBody @Valid ResetPasswordParam param) {
        administratorService.resetPassword(param.getOldPassword(), param.getNewPassword());
    }

    @Operation(summary = "获取当前登录管理员信息")
    @GetMapping
    @AdminAuth
    public AdminResult getAdministrator() {
        return administratorService.getAdministrator();
    }

    private void addAuthTokenCookie(HttpServletResponse response, String token, int maxAgeSeconds) {
        Cookie cookie = new Cookie(CommonConstants.AUTH_TOKEN_COOKIE_ADMIN, token);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(maxAgeSeconds > 0 ? maxAgeSeconds : COOKIE_MAX_AGE_SECONDS);
        cookie.setSecure(false);
        response.addCookie(cookie);
    }

    private void clearAuthTokenCookie(HttpServletResponse response) {
        Cookie cookie = new Cookie(CommonConstants.AUTH_TOKEN_COOKIE_ADMIN, "");
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(0);
        response.addCookie(cookie);
    }
}
