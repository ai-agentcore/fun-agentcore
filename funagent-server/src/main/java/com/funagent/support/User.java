package com.funagent.support;

import com.funagent.support.enums.UserType;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class User {

    private UserType userType;
    private String userId;
}
