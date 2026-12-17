package com.funagent.dto.result.agentcore.access;

import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkspaceGrantResult {
    private String workspaceId;
    private String workspaceName;
    private String regionId;
    private String status;
    private AccessGrantView direct;
    @Builder.Default
    private List<InheritedAccessGrantView> inherited = new ArrayList<>();
    private AccessGrantView effective;
}
