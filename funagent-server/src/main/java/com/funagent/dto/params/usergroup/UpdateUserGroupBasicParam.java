package com.funagent.dto.params.usergroup;

import io.swagger.v3.oas.annotations.media.Schema;
import javax.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "更新用户组基本信息：名称、描述、是否为系统默认用户组")
public class UpdateUserGroupBasicParam {

    @Size(max = 128)
    @Schema(description = "用户组名称")
    private String name;

    @Size(max = 512)
    @Schema(description = "描述")
    private String description;

    @Schema(description = "为 true 时将该用户组设为系统默认用户组，并取消其他用户组的默认标记")
    private Boolean isDefault;
}
