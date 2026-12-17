package com.funagent.dto.result.usermanager;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "用户详情（基本信息）")
public class UserDetailResult {

    private String id;
    private String username;
    private String email;
    private String userGroupId;
    private String userGroupName;
    private String status;
    private LocalDateTime createAt;
    private LocalDateTime lastLoginAt;
}
