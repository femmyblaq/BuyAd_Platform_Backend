package com.devinhy.Buyad_Platform.auth.dto;


import com.devinhy.Buyad_Platform.model.Role;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SelectRoleRequest {

    @NotNull(message = "Please select an account role")
    private Role role;
}
