package com.funagent.service.impl;

import com.funagent.entity.WebProperties;
import com.funagent.repository.WebPropertiesRepository;
import com.funagent.service.WecomTrustedDomainVerificationService;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;

@Slf4j
@Service
@RequiredArgsConstructor
public class WecomTrustedDomainVerificationServiceImpl implements WecomTrustedDomainVerificationService {

    private final WebPropertiesRepository webPropertiesRepository;

    @Override
    @Transactional(readOnly = true)
    public String getCurrentVerificationFileName() {
        return webPropertiesRepository.findAll().stream()
                .filter(w -> w.getProK() != null
                        && WecomTrustedDomainVerificationService.WECOM_VERIFICATION_FILE_KEY
                                .matcher(w.getProK())
                                .matches())
                .max(Comparator.comparing(WebProperties::getUpdatedAt, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(WebProperties::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(WebProperties::getProK)
                .orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> getContentByFileName(String fileName) {
        if (fileName == null
                || !WecomTrustedDomainVerificationService.WECOM_VERIFICATION_FILE_KEY.matcher(fileName).matches()) {
            return Optional.empty();
        }
        return webPropertiesRepository.findById(fileName).map(WebProperties::getProV);
    }

    @Override
    @Transactional
    public String save(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(BAD_REQUEST, "请选择要上传的文件");
        }
        String original = file.getOriginalFilename();
        if (original == null || !original.toLowerCase(Locale.ROOT).endsWith(".txt")) {
            throw new ResponseStatusException(BAD_REQUEST, "文件名须以 .txt 结尾");
        }
        String safeName = Paths.get(original).getFileName().toString();
        if (!safeName.toLowerCase(Locale.ROOT).endsWith(".txt")) {
            throw new ResponseStatusException(BAD_REQUEST, "文件名须以 .txt 结尾");
        }
        if (!WecomTrustedDomainVerificationService.WECOM_VERIFICATION_FILE_KEY.matcher(safeName).matches()) {
            throw new ResponseStatusException(BAD_REQUEST, "文件名须匹配 WW_*.txt（如企业微信下发的 WW_verify_xxx.txt）");
        }
        final String content;
        try {
            content = new String(file.getBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            log.error("Failed to read WeCom verification upload {}", safeName, e);
            throw new ResponseStatusException(INTERNAL_SERVER_ERROR, "读取上传文件失败");
        }
        LocalDateTime now = LocalDateTime.now();
        webPropertiesRepository
                .findById(safeName)
                .map(existing -> {
                    existing.setProV(content);
                    existing.setUpdatedAt(now);
                    return webPropertiesRepository.save(existing);
                })
                .orElseGet(() -> webPropertiesRepository.save(WebProperties.builder()
                        .proK(safeName)
                        .proV(content)
                        .createdAt(now)
                        .updatedAt(now)
                        .build()));
        log.info("Stored WeCom trusted-domain verification file in web_properties: {}", safeName);
        return safeName;
    }
}
