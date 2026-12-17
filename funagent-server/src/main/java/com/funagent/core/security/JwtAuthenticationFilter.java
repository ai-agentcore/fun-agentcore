package com.funagent.core.security;

import com.funagent.core.constant.CommonConstants;
import com.funagent.core.utils.TokenUtil;
import com.funagent.support.User;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain)
            throws IOException, ServletException {

        try {
            String token = TokenUtil.getTokenFromRequest(request);
            if (token != null) {
                if (TokenUtil.isTokenRevoked(token)) {
                    log.debug("Token revoked");
                    SecurityContextHolder.clearContext();
                } else {
                    try {
                        User user = TokenUtil.parseUser(token);
                        String role = CommonConstants.ROLE_PREFIX + user.getUserType().name();
                        Authentication authentication =
                                new UsernamePasswordAuthenticationToken(
                                        user.getUserId(),
                                        null,
                                        Collections.singletonList(new SimpleGrantedAuthority(role)));
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    } catch (Exception e) {
                        log.debug("Token auth failed: {}", e.getMessage());
                        SecurityContextHolder.clearContext();
                    }
                }
            }
        } catch (Exception e) {
            log.debug("Token error: {}", e.getMessage());
            SecurityContextHolder.clearContext();
        }
        chain.doFilter(request, response);
    }
}
