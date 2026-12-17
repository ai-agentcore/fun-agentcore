package com.funagent.dto.result.developer.acr;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "ACR 镜像仓库项")
public class AcrRepositoryResult {

    @Schema(description = "企业版仓库 ID")
    private String repoId;

    @Schema(description = "仓库命名空间")
    private String repoNamespace;

    @Schema(description = "仓库名称")
    private String repoName;

    @Schema(description = "仓库类型：PUBLIC / PRIVATE")
    private String repoType;

    @Schema(description = "企业版镜像仓库域名，用于拼接完整镜像地址")
    private String repoDomain;
}
