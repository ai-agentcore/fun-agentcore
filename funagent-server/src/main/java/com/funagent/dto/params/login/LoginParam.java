package com.funagent.dto.params.login;

import javax.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginParam {
    @NotBlank(message = "Username cannot be blank")
    private String username;

    @NotBlank(message = "Password cannot be blank")
    private String password;
}
