package com.funagent.service;

import com.funagent.dto.result.developer.acr.AcrImageTagResult;
import com.funagent.dto.result.developer.acr.AcrInstanceResult;
import com.funagent.dto.result.developer.acr.AcrRepositoryResult;
import java.util.List;

/**
 * 查询阿里云容器镜像服务（ACR）资源，供代码创建型（镜像部署）表单选择镜像。
 * 仅支持企业版：CR OpenAPI 2018-12-01（需 instanceId）。
 */
public interface AcrListService {

    /** 列出企业版 ACR 实例。 */
    List<AcrInstanceResult> listInstances();

    /**
     * 列出镜像仓库。
     *
     * @param instanceType enterprise（企业版）
     * @param instanceId 企业版实例 ID
     */
    List<AcrRepositoryResult> listRepositories(String instanceType, String instanceId);

    /**
     * 列出某仓库的镜像版本（tag）。
     *
     * @param instanceType enterprise（企业版）
     * @param instanceId 企业版实例 ID
     * @param repoId 企业版仓库 ID
     * @param repoNamespace 保留参数，不使用
     * @param repoName 保留参数，不使用
     */
    List<AcrImageTagResult> listImageTags(
            String instanceType, String instanceId, String repoId, String repoNamespace, String repoName);
}
