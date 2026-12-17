package com.funagent.dto.params.agentcore.access;

import java.util.ArrayList;
import java.util.List;
import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class WorkspaceQuotaOverridesParam {
    @NotBlank
    private String workspaceId;

    @Valid
    private List<UpdateUserWorkspaceQuotaParam.ResourceQuotaItem> items = new ArrayList<>();

    public UpdateUserWorkspaceQuotaParam toUpdateParam() {
        UpdateUserWorkspaceQuotaParam result = new UpdateUserWorkspaceQuotaParam();
        result.setItems(items);
        return result;
    }
}
