package com.funagent.service;

import com.funagent.dto.params.developer.auth.DeveloperLoginParam;
import com.funagent.dto.params.developer.auth.DeveloperRegisterParam;
import com.funagent.dto.params.developer.auth.SendRegisterCodeParam;
import com.funagent.dto.params.developer.auth.DeveloperSsoLoginParam;
import com.funagent.dto.result.common.AuthResult;
import com.funagent.dto.result.developer.auth.DeveloperDetailResult;
import com.funagent.dto.result.developer.auth.DeveloperRegisterResult;
import com.funagent.dto.result.developer.auth.DingtalkAuthorizeUrlResult;
import com.funagent.dto.result.developer.auth.FeishuAuthorizeUrlResult;
import com.funagent.dto.result.developer.auth.OidcAuthorizeUrlResult;
import com.funagent.dto.result.developer.auth.OidcCallbackResult;
import com.funagent.dto.result.developer.auth.WecomAuthorizeUrlResult;
import javax.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;

public interface DeveloperAuthService {

    AuthResult loginByEmail(DeveloperLoginParam param);

    AuthResult loginBySso(DeveloperSsoLoginParam param);

    /**
     * 发送注册验证码到邮箱，验证码有效期内可用于注册时校验。
     */
    void sendRegisterCode(SendRegisterCodeParam param);

    DeveloperRegisterResult register(DeveloperRegisterParam param);

    /**
     * OIDC 授权码流：获取 IdP 授权 URL，前端重定向用户到该 URL。
     *
     * @param callbackUrl 后端 callback 的完整 URL（与 IdP 配置的 redirect_uri 一致）
     */
    OidcAuthorizeUrlResult getOidcAuthorizeUrl(String callbackUrl);

    /**
     * OIDC 授权码流：用 code 换 token，验签 id_token，关联/创建用户，返回携带本系统 token 的跳转 URL。
     *
     * @param code   IdP 回调带来的 authorization code
     * @param state  与 getOidcAuthorizeUrl 返回的 state 一致
     * @param callbackUri 本次回调的完整 URL（必须与请求授权时使用的 redirect_uri 一致）
     * @return 跳转 URL 及本系统 token（用于设置 Cookie 并 302 重定向）
     */
    OidcCallbackResult handleOidcCallback(String code, String state, String callbackUri);

    /**
     * 企业微信登录：获取企业微信授权 URL，前端重定向用户到该 URL。
     *
     * @param callbackUrl 后端 callback 的完整 URL
     */
    WecomAuthorizeUrlResult getWecomAuthorizeUrl(String callbackUrl);

    /**
     * 企业微信登录：用 code 换取用户身份，关联/创建用户，返回携带本系统 token 的跳转 URL。
     *
     * @param code  企业微信回调带来的 authorization code
     * @param state 与 getWecomAuthorizeUrl 返回的 state 一致
     * @param callbackUri 本次回调的完整 URL
     * @return 跳转 URL 及本系统 token（用于设置 Cookie 并 302 重定向）
     */
    OidcCallbackResult handleWecomCallback(String code, String state, String callbackUri);

    /**
     * 企业微信内嵌扫码登录：前端通过 JSSDK 拿到 code 后直接调用此方法换取本系统 token。
     * 与 handleWecomCallback 共享用户关联逻辑，但不做重定向。
     *
     * @param code 企业微信 JSSDK onLoginSuccess 回调返回的 authorization code
     * @return 本系统 JWT token
     */
    AuthResult handleWecomCodeLogin(String code);

    /**
     * 企业微信 SSO 调试回调：记录请求参数并串联 gettoken（带缓存）与 getuserinfo，用于联调观测。
     */
    ResponseEntity<String> handleWecomSsoCallback(
            HttpServletRequest request, String code, String state);

    /**
     * 飞书网页 SSO：返回 QR SDK 所需的 client_id、OAuth redirect_uri（后端回调）、state。
     *
     * @param callbackUrl 与飞书开放平台「重定向 URL」一致的完整后端回调地址
     */
    FeishuAuthorizeUrlResult getFeishuAuthorizeUrl(String callbackUrl);

    /**
     * 飞书 OAuth 回调：校验 state，用 code 换 user_access_token，拉取用户信息，写入 Cookie 并返回前端跳转 URL。
     */
    OidcCallbackResult handleFeishuSsoCallback(String code, String state, String callbackUri);

    /**
     * 钉钉扫码 SSO：返回 DTFrameLogin 所需的 client_id、后端 OAuth 回调 redirect_uri、state。
     *
     * <p>回调地址由管理后台「登录成功后跳转 URL」解析对外 scheme/host/port，再拼接 contextPath 与固定路径，与钉钉开放平台登记一致。
     *
     * @param contextPath {@link javax.servlet.http.HttpServletRequest#getContextPath()}，根部署多为空串
     */
    DingtalkAuthorizeUrlResult getDingtalkAuthorizeUrl(String contextPath);

    /**
     * 与 {@link #getDingtalkAuthorizeUrl(String)} 返回的 {@code redirect_uri} 相同，供 OAuth 回调侧与缓存校验等使用。
     */
    String buildDingtalkOAuthCallbackUrl(String contextPath);

    /**
     * 钉钉 OAuth 回调：校验 state，用 code（或 authCode）换 token，拉取用户信息，写入 Cookie 并返回前端跳转 URL。
     */
    OidcCallbackResult handleDingtalkSsoCallback(String code, String authCode, String state, String callbackUri);

    /**
     * 获取当前登录开发者详情，用于 GET /developer/account。未登录或用户不存在时抛出异常由上层返回 401。
     */
    DeveloperDetailResult getCurrentUserDetail(HttpServletRequest request);

    /**
     * 更新当前登录开发者密码（不校验旧密码）。未登录或用户不存在时抛出异常由上层返回 401。
     */
    void updatePassword(HttpServletRequest request, String newPassword);
}
