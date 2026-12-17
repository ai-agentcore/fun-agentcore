package com.funagent.dto.result.agentcore.access;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InheritedAccessGrantView {
    private String userGroupId;
    private String userGroupName;
    private String accessMode;
}
