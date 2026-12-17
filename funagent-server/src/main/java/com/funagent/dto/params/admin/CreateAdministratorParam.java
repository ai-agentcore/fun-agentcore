package com.funagent.dto.params.admin;

import javax.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CreateAdministratorParam {

    @NotBlank(message = "Username cannot be blank")
    private String username;

    @NotBlank(message = "Password cannot be blank")
    private String password;
}
