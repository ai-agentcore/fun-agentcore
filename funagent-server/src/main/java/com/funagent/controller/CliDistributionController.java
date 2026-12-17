package com.funagent.controller;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import javax.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.util.StreamUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.context.annotation.PropertySource;

/**
 * funagent CLI(fun)分发：安装脚本、二进制下载、版本查询。
 *
 * <p>使用 {@link Controller}(非 {@link org.springframework.web.bind.annotation.RestController}),
 * 故映射在应用根路径 {@code /cli/**},与 {@link com.funagent.config.WebMvcConfig} 的 {@code /api} 前缀无关;
 * 返回 {@code byte[]}/{@link Resource} 以绕开 {@code ResponseWrapAdvice} 的 JSON 信封包装。
 */
@Controller
@PropertySource("classpath:cli-build.properties")
public class CliDistributionController {

    private static final MediaType TEXT_SH = MediaType.parseMediaType("text/x-sh; charset=UTF-8");

    /** 支持下载的 os/arch 白名单,值为 dist/ 下的二进制文件名。 */
    private static final Map<String, String> BINARIES = Map.of(
            "darwin/amd64", "fun-darwin-amd64",
            "darwin/arm64", "fun-darwin-arm64",
            "linux/amd64", "fun-linux-amd64",
            "linux/arm64", "fun-linux-arm64",
            "windows/amd64", "fun-windows-amd64.exe");

    private static final Set<String> ALLOWED = BINARIES.keySet();

    @Value("${cli.version:dev}")
    private String cliVersion;

    /** 安装脚本:curl -sSL <base>/cli/install.sh | sh。占位符 __BASE_URL__ 用请求推导的地址替换。 */
    @GetMapping("/cli/install.sh")
    public ResponseEntity<byte[]> installScript(HttpServletRequest request) throws IOException {
        ClassPathResource tpl = new ClassPathResource("cli/install.sh.tpl");
        if (!tpl.exists()) {
            return ResponseEntity.notFound().build();
        }
        String script;
        try (InputStream in = tpl.getInputStream()) {
            script = StreamUtils.copyToString(in, StandardCharsets.UTF_8);
        }
        script = script.replace("__BASE_URL__", baseUrl(request));
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(TEXT_SH)
                .body(script.getBytes(StandardCharsets.UTF_8));
    }

    /** 按 os/arch 下载对应二进制。 */
    @GetMapping("/cli/bin/{os}/{arch}")
    public ResponseEntity<Resource> binary(@PathVariable("os") String os, @PathVariable("arch") String arch) {
        String key = os + "/" + arch;
        String file = BINARIES.get(key);
        if (file == null) {
            return ResponseEntity.notFound().build();
        }
        Resource resource = new ClassPathResource("cli-bin/" + file);
        if (!resource.exists()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=fun")
                .body(resource);
    }

    /** 当前 CLI 版本。 */
    @GetMapping("/cli/version")
    public ResponseEntity<byte[]> version() {
        String json = "{\"version\":\"" + cliVersion + "\"}";
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.APPLICATION_JSON)
                .body(json.getBytes(StandardCharsets.UTF_8));
    }

    /** 推导对外基础地址,优先反向代理头 X-Forwarded-Proto / X-Forwarded-Host。 */
    private String baseUrl(HttpServletRequest request) {
        String proto = header(request, "X-Forwarded-Proto");
        if (proto == null) {
            proto = request.getScheme();
        }
        String host = header(request, "X-Forwarded-Host");
        if (host != null) {
            return proto + "://" + host;
        }
        host = request.getServerName();
        int port = request.getServerPort();
        boolean defaultPort = ("http".equals(proto) && port == 80) || ("https".equals(proto) && port == 443);
        return defaultPort ? proto + "://" + host : proto + "://" + host + ":" + port;
    }

    private String header(HttpServletRequest request, String name) {
        String v = request.getHeader(name);
        if (!StringUtils.hasText(v)) {
            return null;
        }
        // X-Forwarded-* 可能是逗号分隔的链,取第一个。
        int comma = v.indexOf(',');
        return (comma >= 0 ? v.substring(0, comma) : v).trim();
    }
}
