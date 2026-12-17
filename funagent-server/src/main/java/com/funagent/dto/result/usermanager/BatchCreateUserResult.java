package com.funagent.dto.result.usermanager;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "批量创建用户结果：仅返回创建/更新失败的用户列表")
public class BatchCreateUserResult {

    @Schema(description = "失败的用户列表（邮箱、用户名、失败原因）")
    private List<BatchCreateUserFailureItem> failedUsers;

    @Schema(description = "参与处理的总行数（含解析失败等）")
    private Integer totalRows;

    @Schema(description = "成功创建或视为成功的行数")
    private Integer successCount;
}
