package com.funagent.service.impl;

import com.aliyun.cr20181201.models.ListInstanceRequest;
import com.aliyun.cr20181201.models.ListRepositoryRequest;
import com.aliyun.cr20181201.models.ListRepoTagRequest;
import com.aliyun.teautil.models.RuntimeOptions;
import com.aliyun.tea.TeaException;
import com.aliyun.tea.TeaModel;
import com.funagent.client.InfrastructureClientFactory;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.dto.result.developer.acr.AcrImageTagResult;
import com.funagent.dto.result.developer.acr.AcrInstanceResult;
import com.funagent.dto.result.developer.acr.AcrRepositoryResult;
import com.funagent.service.AcrListService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** Enterprise ACR image selectors using the official OpenAPI SDK. */
@Service
@RequiredArgsConstructor
public class AcrListServiceImpl implements AcrListService {
    private static final int PAGE_SIZE = 100;
    private static final int MAX_PAGES = 50;
    private final InfrastructureClientFactory clients;

    @Override
    @SneakyThrows
    public List<AcrInstanceResult> listInstances() {
        var client = clients.acr();
        List<AcrInstanceResult> results = new ArrayList<>();
        for (int page = 1; page <= MAX_PAGES; page++) {
            var response = client.listInstanceWithOptions(new ListInstanceRequest()
                    .setPageSize(PAGE_SIZE).setPageNo(page), runtime());
            assertSuccess(response.getBody(), response.getStatusCode());
            var batch = response.getBody().getInstances();
            for (var item : batch) {
                results.add(AcrInstanceResult.builder().instanceId(item.getInstanceId())
                        .instanceName(item.getInstanceName()).instanceStatus(item.getInstanceStatus()).build());
            }
            if (batch.size() < PAGE_SIZE) break;
        }
        return results;
    }

    @Override
    @SneakyThrows
    public List<AcrRepositoryResult> listRepositories(String instanceType, String instanceId) {
        requireEnterprise(instanceType);
        if (!StringUtils.hasText(instanceId)) throw new BusinessException(ErrorCode.INVALID_PARAMETER, "企业版需传 instanceId");
        String id = instanceId.trim();
        String instanceName = listInstances().stream().filter(item -> id.equals(item.getInstanceId()))
                .map(AcrInstanceResult::getInstanceName).findFirst().orElse(null);
        String domain = StringUtils.hasText(instanceName)
                ? instanceName + "-registry-vpc." + clients.regionId() + ".cr.aliyuncs.com" : null;
        var client = clients.acr();
        List<AcrRepositoryResult> results = new ArrayList<>();
        for (int page = 1; page <= MAX_PAGES; page++) {
            var response = client.listRepositoryWithOptions(new ListRepositoryRequest().setInstanceId(id)
                    .setPageSize(PAGE_SIZE).setPageNo(page), runtime());
            assertSuccess(response.getBody(), response.getStatusCode());
            var batch = response.getBody().getRepositories();
            for (var item : batch) {
                results.add(AcrRepositoryResult.builder().repoId(item.getRepoId()).repoNamespace(item.getRepoNamespaceName())
                        .repoName(item.getRepoName()).repoType(item.getRepoType()).repoDomain(domain).build());
            }
            if (batch.size() < PAGE_SIZE) break;
        }
        return results;
    }

    @Override
    @SneakyThrows
    public List<AcrImageTagResult> listImageTags(
            String instanceType, String instanceId, String repoId, String repoNamespace, String repoName) {
        requireEnterprise(instanceType);
        if (!StringUtils.hasText(instanceId) || !StringUtils.hasText(repoId)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "企业版需传 instanceId 和 repoId");
        }
        var client = clients.acr();
        List<AcrImageTagResult> results = new ArrayList<>();
        for (int page = 1; page <= MAX_PAGES; page++) {
            var response = client.listRepoTagWithOptions(new ListRepoTagRequest().setInstanceId(instanceId.trim())
                    .setRepoId(repoId.trim()).setPageSize(PAGE_SIZE).setPageNo(page), runtime());
            assertSuccess(response.getBody(), response.getStatusCode());
            var batch = response.getBody().getImages();
            for (var item : batch) {
                results.add(AcrImageTagResult.builder().tag(item.getTag()).imageSize(item.getImageSize())
                        .digest(item.getDigest()).imageUpdate(item.getImageUpdate()).build());
            }
            if (batch.size() < PAGE_SIZE) break;
        }
        return results;
    }

    // ACR can report business failures in HTTP 200; its response schema supplies Code without Message.
    private static void assertSuccess(TeaModel body, Integer statusCode) {
        Map<String, Object> data = new LinkedHashMap<>(body.toMap());
        if (Boolean.FALSE.equals(data.get("IsSuccess"))) {
            data.put("statusCode", statusCode);
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("code", data.get("Code"));
            error.put("message", data.get("Code"));
            error.put("data", data);
            throw new TeaException(error);
        }
    }

    private static void requireEnterprise(String instanceType) {
        if (!"enterprise".equalsIgnoreCase(instanceType)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "仅支持企业版 ACR，不支持个人版");
        }
    }

    private static RuntimeOptions runtime() { return new RuntimeOptions().setAutoretry(false); }
}
