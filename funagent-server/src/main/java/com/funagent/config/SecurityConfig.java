package com.funagent.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.funagent.core.logging.AccessLogFilter;
import com.funagent.core.response.Response;
import com.funagent.core.security.ApiKeyAuthenticationFilter;
import com.funagent.core.security.JwtAuthenticationFilter;
import com.funagent.service.AdminApiKeyService;
import java.io.IOException;
import java.util.Collections;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Security config: JWT + whitelist. OAuth2/OIDC SSO uses {@link com.funagent.config.oauth2.DbBackedClientRegistrationRepository}
 * for client registration from DB; SSO authorize/callback are handled by DeveloperAuthController and DeveloperAuthService.
 */
@Configuration
@RequiredArgsConstructor
@Slf4j
@EnableWebSecurity
@EnableGlobalMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

    private final AdminApiKeyService adminApiKeyService;

    private static final String[] AUTH_WHITELIST = {
        "/api/admins/init",
        "/api/admins/need-init",
        "/api/admins/login",
        "/api/developer/login",
        "/api/developer/login/sso",
        "/api/developer/register",
        "/api/developer/auth/send-register-code",
        "/api/developer/auth/sso/authorize",
        "/api/developer/auth/sso/callback",
        "/api/developer/auth/wecom/authorize",
        "/api/developer/auth/wecom/callback",
        "/api/developer/auth/wecom/login",
        "/api/developer/auth/wecom-sso/callback",
        "/api/developer/auth/feishu/authorize",
        "/api/developer/auth/feishu-sso/callback",
        "/api/developer/auth/dingtalk/authorize",
        "/api/developer/auth/dingtalk-sso/callback"
    };

    private static final String[] SWAGGER_WHITELIST = {
        "/api/funagent/swagger-ui.html", "/api/funagent/swagger-ui/**", "/api/funagent/v3/api-docs/**"
    };

    private static final String[] SYSTEM_WHITELIST = {"/favicon.ico", "/error", "/health"};

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .sessionManagement(
                        session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(unauthorizedEntryPoint())
                        .accessDeniedHandler(accessDeniedHandler()))
                .authorizeRequests(auth -> auth
                        .antMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .antMatchers(AUTH_WHITELIST).permitAll()
                        .antMatchers(SWAGGER_WHITELIST).permitAll()
                        .antMatchers(SYSTEM_WHITELIST).permitAll()
                        .antMatchers("/api/system/**").hasRole("ADMIN")
                        .antMatchers("/api/manage/**").hasRole("ADMIN")
                        .antMatchers("/api/user-groups/**", "/api/auth-config/**").hasRole("ADMIN")
                        .antMatchers("/api/developer/login", "/api/developer/login/sso", "/api/developer/register",
                                "/api/developer/auth/sso/authorize", "/api/developer/auth/sso/callback",
                                "/api/developer/auth/wecom/authorize", "/api/developer/auth/wecom/callback",
                                "/api/developer/auth/wecom-sso/callback",
                                "/api/developer/auth/feishu/authorize", "/api/developer/auth/feishu-sso/callback",
                                "/api/developer/auth/dingtalk/authorize", "/api/developer/auth/dingtalk-sso/callback")
                        .permitAll()
                        .antMatchers("/api/developer/**").hasRole("DEVELOPER")
                        // 管理后台页面仅允许匿名（未登录）或 ADMIN；user 登录后访问 /admin 返回 403，与 admin cookie 隔离
                        .antMatchers("/admin", "/admin/**").access("isAnonymous() or hasRole('ADMIN')")
                        // 主应用 /user、静态资源等
                        .anyRequest().permitAll())
                .addFilterBefore(
                        new JwtAuthenticationFilter(), UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(new ApiKeyAuthenticationFilter(adminApiKeyService), JwtAuthenticationFilter.class)
                .addFilterAfter(new AccessLogFilter(), ApiKeyAuthenticationFilter.class);
        return http.build();
    }

    /** 未认证或鉴权失败时：页面请求重定向到对应登录页，API 请求返回 401 JSON。 */
    @Bean
    public AuthenticationEntryPoint unauthorizedEntryPoint() {
        return (request, response, authException) -> {
            String redirect = getLoginRedirectForPageRequest((HttpServletRequest) request);
            if (redirect != null) {
                response.sendRedirect(redirect);
                return;
            }
            sendErrorResponse(response, "UNAUTHORIZED", "认证失败或未提供有效凭证", HttpStatus.UNAUTHORIZED);
        };
    }

    /** 已认证但无权限时：页面请求重定向到对应登录页，API 请求返回 401/403 JSON。 */
    @Bean
    public AccessDeniedHandler accessDeniedHandler() {
        return (request, response, accessDeniedException) -> {
            HttpServletRequest req = (HttpServletRequest) request;
            String redirect = getLoginRedirectForPageRequest(req);
            if (redirect != null) {
                response.sendRedirect(redirect);
                return;
            }
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            boolean isAnonymous = auth == null || auth.getPrincipal() == null
                    || "anonymousUser".equals(auth.getPrincipal());
            if (isAnonymous) {
                sendErrorResponse(response, "UNAUTHORIZED", "认证失败或未提供有效凭证", HttpStatus.UNAUTHORIZED);
            } else {
                sendErrorResponse(response, "FORBIDDEN", "权限不足", HttpStatus.FORBIDDEN);
            }
        };
    }

    /**
     * 若为页面请求（GET 且路径为 /admin、/user 及其子路径），返回对应登录页重定向 URL；否则返回 null。
     */
    private static String getLoginRedirectForPageRequest(HttpServletRequest request) {
        if (!"GET".equalsIgnoreCase(request.getMethod())) {
            return null;
        }
        String uri = request.getRequestURI();
        if (uri == null) {
            return null;
        }
        if (uri.equals("/admin") || uri.startsWith("/admin/")) {
            return "/admin/#/login";
        }
        if (uri.equals("/user") || uri.startsWith("/user/")) {
            return "/user/#/login";
        }
        return null;
    }

    private void sendErrorResponse(HttpServletResponse response, String code, String message, HttpStatus httpStatus) throws IOException {
        response.setStatus(httpStatus.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        Response<Object> body = Response.fail(code, message, httpStatus);
        response.getWriter().write(new ObjectMapper().writeValueAsString(body));
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration corsConfig = new CorsConfiguration();
        corsConfig.setAllowedOriginPatterns(Collections.singletonList("*"));
        corsConfig.setAllowedMethods(Collections.singletonList("*"));
        corsConfig.setAllowedHeaders(Collections.singletonList("*"));
        corsConfig.setAllowCredentials(true);
        corsConfig.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", corsConfig);
        return source;
    }
}
