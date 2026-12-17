package com.funagent.dto.params.agentcore.knowledgebase;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import javax.validation.Valid;
import javax.validation.constraints.*;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned contract derived from the published OpenAPI schema. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "CompleteAssetUploadParam")
public class CompleteAssetUploadParam {

    @Schema(description = "BeginAssetUpload 返回的 uploadId，必须与资产当前上传会话及当前上传目标代次匹配。", required = true)
    @NotNull
    private String uploadId;


}
