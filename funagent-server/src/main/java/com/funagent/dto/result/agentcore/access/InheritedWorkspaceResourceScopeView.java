package com.funagent.dto.result.agentcore.access;

import com.funagent.dto.params.agentcore.access.SelectedWorkspaceResources;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InheritedWorkspaceResourceScopeView {
    private String userGroupId;
    private String userGroupName;
    private String accessMode;
    private SelectedWorkspaceResources selectedResources;
}
