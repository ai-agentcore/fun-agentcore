package com.funagent.dto.result.admin;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "API Key 信息")
public class ApiKeyResult {

    @Schema(description = "API Key ID")
    private String id;

    @Schema(description = "名称")
    private String name;

    @Schema(description = "API Key 前缀（用于识别），完整 key 仅在创建时返回一次")
    private String prefix;

    @Schema(description = "完整 API Key，仅在创建时返回")
    private String apiKey;

    @Schema(description = "状态：1=启用，0=禁用")
    private Integer status;

    @Schema(description = "最近使用时间")
    private LocalDateTime lastUsedAt;

    @Schema(description = "过期时间，为空表示永不过期")
    private LocalDateTime expiresAt;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
