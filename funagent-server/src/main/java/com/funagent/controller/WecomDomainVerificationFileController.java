package com.funagent.controller;

import com.funagent.service.WecomTrustedDomainVerificationService;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * 企业微信可信域名归属：按文件名从 {@code web_properties} 返回正文（非 {@link org.springframework.web.bind.annotation.RestController}，
 * 故映射在应用根路径 {@code /WW_*.txt}，与 {@link com.funagent.config.WebMvcConfig} 的 {@code /api} 前缀无关）。
 */
@Controller
@RequiredArgsConstructor
public class WecomDomainVerificationFileController {

    private final WecomTrustedDomainVerificationService wecomTrustedDomainVerificationService;

    @GetMapping("/{filename:WW_.+\\.txt}")
    public ResponseEntity<byte[]> serveVerificationFile(@PathVariable("filename") String filename) {
        return wecomTrustedDomainVerificationService
                .getContentByFileName(filename)
                .map(text -> ResponseEntity.ok()
                        .cacheControl(CacheControl.noStore())
                        .contentType(new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8))
                        .body(text.getBytes(StandardCharsets.UTF_8)))
                .orElse(ResponseEntity.notFound().build());
    }
}
