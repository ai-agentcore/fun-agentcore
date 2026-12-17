package com.funagent.dto.params.manageuser;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import javax.validation.Valid;
import lombok.Data;

@Data
@Schema(description = "批量创建用户请求")
public class BatchCreateUserParam {

    @Valid
    @Schema(description = "用户列表：用户名、邮箱、用户组、可选初始密码")
    private List<BatchCreateUserItemParam> users;
}
