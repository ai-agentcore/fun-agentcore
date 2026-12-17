package com.funagent.service;

import java.util.Optional;

/**
 * 通过阿里云 STS GetCallerIdentity 获取当前凭证对应的 AccountId（阿里云账号 UID）。
 */
public interface AliyunAccountIdService {

    /**
     * 使用给定的 AccessKey / AccessSecret（及可选 STS Token）调用 STS GetCallerIdentity，返回 AccountId。
     *
     * @param accessKey    Access Key ID
     * @param accessSecret Access Key Secret
     * @param stsToken     STS Token，临时凭证时使用，可为 null
     * @param regionId     地域 ID，用于构造 STS endpoint：sts.{regionId}.aliyuncs.com
     * @return AccountId，调用失败或无有效凭证时返回 empty
     */
    Optional<String> getAccountId(String accessKey, String accessSecret, String stsToken, String regionId);
}
