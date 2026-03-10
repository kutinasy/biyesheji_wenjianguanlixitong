package com.tenghui.dms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UserUpdateRequest {
    @NotBlank
    private String displayName;
    private String email;
    private String phone;
    @NotNull
    private Long departmentId;
    @NotNull
    private Long roleId;
}
