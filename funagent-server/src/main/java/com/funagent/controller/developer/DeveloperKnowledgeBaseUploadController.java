package com.funagent.controller.developer;

import com.funagent.core.annotation.DeveloperAuth;
import com.funagent.core.exception.ErrorCode;
import com.funagent.core.response.Response;
import com.funagent.dto.params.agentcore.knowledgebase.BeginAssetUploadParam;
import com.funagent.dto.result.agentcore.knowledgebase.AssetResult;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.KnowledgeBaseFileUploadService;
import com.funagent.support.enums.AgentCoreResourceType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

@RestController
@RequestMapping("/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}/assets")
@DeveloperAuth
@RequiredArgsConstructor
@Tag(name = "知识库文件上传", description = "由 FunAgent 上传文件并提交 AgentCore 处理")
public class DeveloperKnowledgeBaseUploadController {
    private final AgentCoreAccessControlService access;
    private final KnowledgeBaseFileUploadService uploads;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(operationId = "uploadKnowledgeBaseFile", summary = "上传知识库文件",
            description = "multipart 的 file 为原始文件，params 为 application/json 格式的 BeginAssetUploadParam；"
                    + "通过 clientToken 保持重试幂等。返回受理后的资产状态，处理进度通过 GetAsset 查询。")
    public AssetResult uploadKnowledgeBaseFile(@PathVariable String workspaceId,
            @PathVariable String knowledgeBaseId, @RequestParam String clientToken,
            @Valid @RequestPart("params") BeginAssetUploadParam params,
            @RequestPart("file") MultipartFile file, HttpServletResponse response) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE, knowledgeBaseId);
        response.setHeader("Cache-Control", "no-store");
        return uploads.upload(workspaceId, knowledgeBaseId, clientToken, params, file);
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<Response<Void>> missingPart(MissingServletRequestPartException error) {
        return ResponseEntity.badRequest().body(Response.fail(
                ErrorCode.INVALID_PARAMETER.name(), error.getMessage(), HttpStatus.BAD_REQUEST));
    }
}
