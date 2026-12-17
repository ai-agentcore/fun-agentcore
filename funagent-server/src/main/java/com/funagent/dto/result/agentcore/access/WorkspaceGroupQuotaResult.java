package com.funagent.dto.result.agentcore.access;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkspaceGroupQuotaResult {
    private String userGroupId;
    private String workspaceId;
    private List<ResourceQuota> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ResourceQuota {
        private String resourceType;
        private Long groupLimit;
        private long systemDefaultLimit;
        private long limit;
        private String source;
    }
}
