package com.funagent.dto.result.usergroup;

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
@Schema(description = "用户组列表项：基础信息、用户数量和创建时间")
public class UserGroupListItemResult {

    @Schema(description = "用户组 ID（UUID）")
    private String id;

    @Schema(description = "用户组名称")
    private String name;

    @Schema(description = "描述")
    private String description;

    @Schema(description = "该用户组下的用户数量")
    private Long userCount;

    @Schema(description = "是否为系统默认用户组（新用户默认归属等）")
    private Boolean isDefault;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
