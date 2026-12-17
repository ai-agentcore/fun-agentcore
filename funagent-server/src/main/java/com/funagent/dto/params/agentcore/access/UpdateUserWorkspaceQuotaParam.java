package com.funagent.dto.params.agentcore.access;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import javax.validation.Valid;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "全量更新当前配置层的 AgentCore 资源创建配额")
public class UpdateUserWorkspaceQuotaParam {

    @Valid
    private List<ResourceQuotaItem> items = new ArrayList<>();

    @Data
    public static class ResourceQuotaItem {
        @NotBlank
        private String resourceType;

        @Min(value = -1, message = "limit 只能为 -1 或非负整数")
        private long limit;
    }
}
