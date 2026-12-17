package com.funagent.service;

import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.web.multipart.MultipartFile;

/**
 * 企业微信「可信域名归属认证」校验文件：内容持久化到 {@code web_properties}（多机部署共享 DB），
 * 根路径 {@code /WW_*.txt} 由 {@link com.funagent.controller.WecomDomainVerificationFileController} 读取库表返回。
 */
public interface WecomTrustedDomainVerificationService {

    Pattern WECOM_VERIFICATION_FILE_KEY = Pattern.compile("^WW_[^/\\\\]+\\.txt$", Pattern.CASE_INSENSITIVE);

    /**
     * 当前库中按 {@link #WECOM_VERIFICATION_FILE_KEY} 匹配、{@code updated_at} 最新的一条文件名；无则 null。
     */
    String getCurrentVerificationFileName();

    /**
     * 读取已存储的校验文件正文（UTF-8 文本）。
     */
    Optional<String> getContentByFileName(String fileName);

    /**
     * 读取上传文件内容，以文件名为 {@code web_properties.pro_k}、正文为 {@code pro_v} 保存或更新。
     *
     * @return 使用的文件名（与 {@code pro_k} 一致）
     */
    String save(MultipartFile file);
}
