package com.funagent.controller.admin;

import com.funagent.core.annotation.AdminAuth;
import com.funagent.core.security.ContextHolder;
import com.funagent.dto.params.admin.CreateApiKeyParam;
import com.funagent.dto.params.admin.UpdateApiKeyParam;
import com.funagent.dto.result.admin.ApiKeyResult;
import com.funagent.service.AdminApiKeyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Tag(name = "API Key 管理", description = "管理员 API Key 的创建、查询、更新、删除")
@RestController
@RequestMapping("/admins/api-keys")
@RequiredArgsConstructor
@Validated
@AdminAuth
public class AdminApiKeyController {

    private final AdminApiKeyService adminApiKeyService;
    private final ContextHolder contextHolder;

    private String currentAdminId() {
        return contextHolder.getUser();
    }

    @Operation(summary = "创建 API Key", description = "创建后完整 key 仅返回一次，请妥善保管")
    @PostMapping
    public ApiKeyResult createApiKey(@RequestBody @Valid CreateApiKeyParam param) {
        return adminApiKeyService.createApiKey(currentAdminId(), param);
    }

    @Operation(summary = "获取 API Key 列表")
    @GetMapping
    public List<ApiKeyResult> listApiKeys() {
        return adminApiKeyService.listApiKeys(currentAdminId());
    }

    @Operation(summary = "更新 API Key", description = "可修改名称或启用/禁用")
    @PatchMapping("/{keyId}")
    public ApiKeyResult updateApiKey(
            @PathVariable String keyId, @RequestBody @Valid UpdateApiKeyParam param) {
        return adminApiKeyService.updateApiKey(currentAdminId(), keyId, param);
    }

    @Operation(summary = "删除 API Key")
    @DeleteMapping("/{keyId}")
    public void deleteApiKey(@PathVariable String keyId) {
        adminApiKeyService.deleteApiKey(currentAdminId(), keyId);
    }
}
