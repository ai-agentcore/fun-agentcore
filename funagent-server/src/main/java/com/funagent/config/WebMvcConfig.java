package com.funagent.config;

import java.util.Arrays;
import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.HandlerTypePredicate;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.ContentNegotiationConfigurer;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;
import org.springframework.web.servlet.resource.ResourceResolver;
import org.springframework.web.servlet.resource.ResourceResolverChain;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;

/**
 * 前后端一体：静态资源与 SPA 回退；并为所有后端 API 统一添加 /api 前缀。
 * - 所有 @RestController 的请求映射自动加前缀 /api（如 /developer -> /api/developer）。
 * - 静态文件从 classpath:static/ 提供（主应用在 static/user/，管理后台在 static/admin/）。
 * - 非 API 且无对应静态文件时回退到 user/index.html（主应用 /user）或 admin/index.html（管理后台 /admin），支持前端路由。
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Override
    public void configureContentNegotiation(ContentNegotiationConfigurer configurer) {
        // OSS SDK needs Jackson XML internally; its presence must not change our API's default format.
        configurer.defaultContentType(MediaType.APPLICATION_JSON);
    }

    /** 这些前缀的请求由 Controller 处理，不交给静态/SPA 回退（与 SecurityConfig 中的 /api 前缀一致）。 */
    private static final List<String> API_PATH_PREFIXES = Arrays.asList(
            "/api/developer",
            "/api/manage",
            "/api/system",
            "/api/admins",
            "/api/user-groups",
            "/api/auth-config",
            "/api/funagent"
    );

    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurer.addPathPrefix("/api", HandlerTypePredicate.forAnnotation(RestController.class));
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String resourcePath, Resource location) throws IOException {
                        if (resourcePath == null || resourcePath.isEmpty() || "/".equals(resourcePath)) {
                            return null;
                        }
                        Resource resource = location.createRelative(resourcePath);
                        if (!resource.exists() || !resource.isReadable()) {
                            return null;
                        }
                        // 不返回目录，避免 /admin、/admin/ 被当作目录资源导致无法走 SPA 回退
                        try {
                            if (resource.getFile().isDirectory()) {
                                return null;
                            }
                        } catch (IOException ignored) {
                            // jar 内无法 getFile() 时用 URL 判断：以 / 结尾视为目录
                            if (resource.getURL().toString().endsWith("/")) {
                                return null;
                            }
                        }
                        return resource;
                    }
                })
                .addResolver(new SpaFallbackResolver());
    }

    /**
     * 对非 API 且无静态文件的请求返回对应 SPA 的 index.html。
     */
    private static class SpaFallbackResolver implements ResourceResolver {

        @Override
        public Resource resolveResource(HttpServletRequest request, String requestPath,
                                         List<? extends Resource> locations, ResourceResolverChain chain) {
            if (isApiPath(requestPath)) {
                return null;
            }
            String indexPath = requestPath.startsWith("admin") ? "admin/index.html"
                    : requestPath.startsWith("user") ? "user/index.html" : "index.html";
            for (Resource location : locations) {
                try {
                    Resource index = location.createRelative(indexPath);
                    if (index.exists() && index.isReadable()) {
                        return index;
                    }
                } catch (IOException ignored) {
                }
            }
            return null;
        }

        @Override
        public String resolveUrlPath(String resourcePath, List<? extends Resource> locations,
                                    ResourceResolverChain chain) {
            return null;
        }

        private static boolean isApiPath(String requestPath) {
            String path = requestPath.startsWith("/") ? requestPath : "/" + requestPath;
            for (String prefix : API_PATH_PREFIXES) {
                if (path.equals(prefix) || path.startsWith(prefix + "/")) {
                    return true;
                }
            }
            return false;
        }
    }
}
