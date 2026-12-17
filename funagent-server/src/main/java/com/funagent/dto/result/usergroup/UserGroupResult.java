package com.funagent.dto.result.usergroup;

import com.funagent.dto.converter.OutputConverter;
import com.funagent.entity.UserGroup;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class UserGroupResult implements OutputConverter<UserGroupResult, UserGroup> {

    private String id;
    private String name;
    private String description;
    private Boolean isDefault;
    private LocalDateTime createAt;
    private LocalDateTime updatedAt;
}
