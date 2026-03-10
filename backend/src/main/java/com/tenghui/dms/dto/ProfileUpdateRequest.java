package com.tenghui.dms.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ProfileUpdateRequest {
    @NotBlank(message = "显示名不能为空")
    private String displayName;
    private String email;
    private String phone;
}
