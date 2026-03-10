package com.tenghui.dms.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DepartmentUpsertRequest {
    @NotBlank(message = "departmentCode is required")
    private String departmentCode;

    @NotBlank(message = "departmentName is required")
    private String departmentName;

    private Long leaderUserId;
}

