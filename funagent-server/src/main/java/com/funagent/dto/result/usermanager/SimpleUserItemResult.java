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
@Schema(description = "简要用户列表项：id、username、email、userGroupId、status、lastLoginAt，供添加成员等场景使用")
public class SimpleUserItemResult {

    private String id;
    private String username;
    private String email;

    @Schema(description = "用户组 id")
    private String userGroupId;

    @Schema(description = "状态：1=启用 0=禁用")
    private Integer status;

    @Schema(description = "最后登录时间")
    private LocalDateTime lastLoginAt;
}
