package com.funagent.dto.result.usermanager;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "用户列表项：用户名、邮箱、用户组和状态")
public class UserListItemResult {

    private String id;
    private String username;
    private String email;
    private String userGroupId;
    private String userGroupName;
    private String status;
}
