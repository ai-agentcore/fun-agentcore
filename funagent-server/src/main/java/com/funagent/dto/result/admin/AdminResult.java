package com.funagent.dto.result.admin;

import com.funagent.dto.converter.OutputConverter;
import com.funagent.entity.Administrator;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class AdminResult implements OutputConverter<AdminResult, Administrator> {

    private String adminId;
    private String username;
    private LocalDateTime createAt;
    private LocalDateTime updatedAt;
    /** 最近登录时间 */
    private LocalDateTime lastLoginTime;
    /** 密码脱敏展示，固定为 ******** */
    private String password;
}
