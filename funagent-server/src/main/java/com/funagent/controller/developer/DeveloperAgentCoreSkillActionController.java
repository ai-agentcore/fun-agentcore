package com.funagent.controller.developer;

import com.funagent.core.annotation.DeveloperAuth;
import com.funagent.core.exception.ErrorCode;
import com.funagent.core.response.Response;
import com.funagent.dto.params.agentcore.skill.GetSkillImportFileUrlParam;
import com.funagent.dto.params.agentcore.skill.PrecheckSkillUploadViaOssParam;
import com.funagent.dto.params.agentcore.skill.UploadSkillViaOssParam;
import com.funagent.dto.result.agentcore.skill.SkillImportFileUrlResult;
import com.funagent.dto.result.agentcore.skill.SkillFileUploadResult;
import com.funagent.dto.result.agentcore.skill.SkillUploadPrecheckResult;
import com.funagent.mapper.agentcore.AgentCoreDtoMapper;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.AgentCoreApiService;
import com.funagent.service.AgentCoreSkillService;
import com.funagent.service.SkillFileUploadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import javax.validation.Valid;
import javax.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

@Tag(name = "AgentCore Skill", description = "Skill 代码包上传与导入")
@RestController
@RequestMapping("/developer/workspaces/{workspaceId}/skill-actions")
@RequiredArgsConstructor
@DeveloperAuth
public class DeveloperAgentCoreSkillActionController {

    private final AgentCoreApiService api;
    private final AgentCoreAccessControlService access;
    private final AgentCoreSkillService skillService;
    private final SkillFileUploadService fileUploads;

    @Operation(operationId = "uploadSkillFile", summary = "上传 Skill 代码包并预检",
            description = "由 FunAgent 将 multipart 的 file 上传至 AgentCore 签名地址并返回预检结果；不会创建 Skill 或覆盖草稿。")
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public SkillFileUploadResult uploadFile(@PathVariable String workspaceId,
            @RequestPart("file") MultipartFile file, HttpServletResponse response) {
        access.assertCurrentUserWorkspaceAccess(workspaceId);
        response.setHeader("Cache-Control", "no-store");
        return fileUploads.upload(workspaceId, file);
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<Response<Void>> missingPart(MissingServletRequestPartException error) {
        return ResponseEntity.badRequest().body(Response.fail(
                ErrorCode.INVALID_PARAMETER.name(), error.getMessage(), HttpStatus.BAD_REQUEST));
    }

    @Operation(operationId = "getSkillImportFileUrl", summary = "获取 Skill 代码包上传地址",
            description = "返回 uploadUrl、ossObjectName、contentType、maxSize。调用方按返回的 contentType 将代码包 PUT 到 uploadUrl。")
    @GetMapping("/get-import-file-url")
    public ResponseEntity<SkillImportFileUrlResult> getImportFileUrl(
            @PathVariable String workspaceId, @Valid GetSkillImportFileUrlParam request) {
        access.assertCurrentUserWorkspaceAccess(workspaceId);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(AgentCoreDtoMapper.result(
                api.getSkillImportFileUrl(workspaceId, AgentCoreDtoMapper.toSdk(request)), SkillImportFileUrlResult.class));
    }

    @Operation(operationId = "precheckSkillUploadViaOss", summary = "预检 Skill 代码包",
            description = "按 AgentCore 原字段返回归档中的 Skill 名称、已有资源状态、目标版本和预检结果；不会创建资源。")
    @PostMapping("/precheck-upload-via-oss")
    public List<SkillUploadPrecheckResult> precheck(@PathVariable String workspaceId,
            @RequestBody @Valid PrecheckSkillUploadViaOssParam body) {
        return skillService.precheckUpload(workspaceId, body);
    }

    @Operation(operationId = "uploadSkillViaOss", summary = "导入 Skill 或覆盖草稿内容",
            description = "上传前由服务端预检代码包，以实际 Skill 名称校验授权或创建配额。覆盖已有草稿不重复计数；一次导入一个 Skill。")
    @PostMapping("/upload-via-oss")
    public Response<String> upload(@PathVariable String workspaceId, @RequestBody @Valid UploadSkillViaOssParam body) {
        return Response.ok(skillService.upload(workspaceId, body));
    }
}
