package com.funagent.dto.params.manageuser;

import io.swagger.v3.oas.annotations.media.Schema;
import javax.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "更新用户基本信息：用户名、用户组（不可改邮箱）")
public class UpdateUserBasicParam {

    @Size(max = 128)
    private String username;
    @Schema(description = "用户组 ID（UUID）")
    private String userGroupId;
}
