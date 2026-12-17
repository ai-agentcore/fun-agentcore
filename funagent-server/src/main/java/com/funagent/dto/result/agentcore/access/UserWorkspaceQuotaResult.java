package com.funagent.dto.result.agentcore.access;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "用户在指定 Workspace 下按 AgentCore 资源类型计算的创建配额")
public class UserWorkspaceQuotaResult {

    private String userId;
    private String workspaceId;
    private List<ResourceQuota> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ResourceQuota {
        private String resourceType;

        private Long directLimit;
        private Long groupLimit;
        private long systemDefaultLimit;

        @Schema(description = "创建上限；-1 表示不限，0 表示禁止创建")
        private long limit;

        private String source;

        @Schema(description = "该用户在该 Workspace 中创建且仍存在映射的资源数")
        private long used;

        @Schema(description = "剩余可创建数；不限时为 -1")
        private long remaining;
    }
}
