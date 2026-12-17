package com.funagent.core.security;

import com.funagent.core.constant.CommonConstants;
import com.funagent.service.AdminApiKeyService;
import java.io.IOException;
import java.util.Collections;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * API Key 认证过滤器，在 JWT 过滤器之后执行。
 * 若请求未被 JWT 认证，且 Bearer token 以 "fak_" 前缀开头，则尝试 API Key 认证。
 */
@Slf4j
@RequiredArgsConstructor
public class ApiKeyAuthenticationFilter extends OncePerRequestFilter {

    private static final String API_KEY_PREFIX = "fak_";

    private final AdminApiKeyService adminApiKeyService;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain)
            throws IOException, ServletException {

        Authentication existingAuth = SecurityContextHolder.getContext().getAuthentication();
        if (existingAuth != null
                && existingAuth.isAuthenticated()
                && !(existingAuth instanceof AnonymousAuthenticationToken)) {
            chain.doFilter(request, response);
            return;
        }

        String authHeader = request.getHeader(CommonConstants.AUTHORIZATION_HEADER);
        if (authHeader != null && authHeader.startsWith(CommonConstants.BEARER_PREFIX)) {
            String token = authHeader.substring(CommonConstants.BEARER_PREFIX.length());
            if (token.startsWith(API_KEY_PREFIX)) {
                try {
                    String adminId = adminApiKeyService.authenticateByApiKey(token);
                    if (adminId != null) {
                        String role = CommonConstants.ROLE_PREFIX + "ADMIN";
                        Authentication authentication = new UsernamePasswordAuthenticationToken(
                                adminId,
                                null,
                                Collections.singletonList(new SimpleGrantedAuthority(role)));
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    }
                } catch (Exception e) {
                    log.debug("API Key auth failed: {}", e.getMessage());
                }
            }
        }

        chain.doFilter(request, response);
    }
}
