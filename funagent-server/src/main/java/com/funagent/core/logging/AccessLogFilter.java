package com.funagent.core.logging;

import java.io.IOException;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 记录 HTTP 访问日志到 access.log：开始时间、userId、结束时间、latency（毫秒）、接口名称、
 * requestId、traceId（data 内 requestId）、code；错误时包含 errMessage。
 * 全局注册，所有到达 Controller 的请求自动记录，无需在 Controller 中手动添加。
 */
@Order(Ordered.LOWEST_PRECEDENCE - 1)
public class AccessLogFilter extends OncePerRequestFilter {

    private static final String ATTR_START_TIME = AccessLogFilter.class.getName() + ".startTime";
    private static final Logger ACCESS_LOG = LoggerFactory.getLogger("com.funagent.core.logging.AccessLog");

    /** 与响应体一致的 requestId，由本 Filter 在入口设置，供 ResponseWrapAdvice/ExceptionAdvice 使用 */
    public static final String ATTR_REQUEST_ID = "accessLog.requestId";
    /** 响应 data 内部的 requestId（traceId），由 ResponseWrapAdvice 设置 */
    public static final String ATTR_TRACE_ID = "accessLog.traceId";
    /** 响应 code，由 ResponseWrapAdvice 或 ExceptionAdvice 设置 */
    public static final String ATTR_CODE = "accessLog.code";
    /** 错误时的 message，由 ResponseWrapAdvice 或 ExceptionAdvice 设置 */
    public static final String ATTR_ERR_MESSAGE = "accessLog.errMessage";

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain)
            throws ServletException, IOException {
        long startMillis = System.currentTimeMillis();
        request.setAttribute(ATTR_START_TIME, startMillis);
        String requestId = UUID.randomUUID().toString().replace("-", "").toUpperCase();
        request.setAttribute(ATTR_REQUEST_ID, requestId);

        try {
            chain.doFilter(request, response);
        } finally {
            long endMillis = System.currentTimeMillis();
            long latencyMs = endMillis - startMillis;
            String startTime = DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(startMillis));
            String endTime = DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(endMillis));
            String userId = resolveUserId();
            String uri = request.getRequestURI();
            if (request.getQueryString() != null) {
                uri = uri + "?" + request.getQueryString();
            }
            String traceId = nullToDash(request.getAttribute(ATTR_TRACE_ID));
            String code = nullToDash(request.getAttribute(ATTR_CODE));
            String errMessage = nullToDash(request.getAttribute(ATTR_ERR_MESSAGE));
            ACCESS_LOG.info("{} {} {} {} {} {} {} {} {}", startTime, userId, endTime, latencyMs, uri, requestId, traceId, code, errMessage);
        }
    }

    private static String nullToDash(Object v) {
        return v == null || (v instanceof String && ((String) v).isEmpty()) ? "-" : v.toString();
    }

    private String resolveUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken
                || "anonymousUser".equals(auth.getPrincipal())) {
            return "-";
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof String) {
            return (String) principal;
        }
        return principal != null ? principal.toString() : "-";
    }
}
