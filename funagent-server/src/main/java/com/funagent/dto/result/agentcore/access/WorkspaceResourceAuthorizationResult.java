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
public class WorkspaceResourceAuthorizationResult {
    private String workspaceId;
    private WorkspaceResourceScopeView direct;
    @Builder.Default
    private List<InheritedWorkspaceResourceScopeView> inherited = new ArrayList<>();
    private WorkspaceResourceScopeView effective;
}
