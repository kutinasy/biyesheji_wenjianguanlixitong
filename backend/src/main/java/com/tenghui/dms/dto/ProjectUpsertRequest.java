package com.tenghui.dms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import lombok.Data;

@Data
public class ProjectUpsertRequest {
    @NotBlank(message = "projectCode is required")
    private String projectCode;

    @NotBlank(message = "projectName is required")
    private String projectName;

    @NotNull(message = "departmentId is required")
    private Long departmentId;

    private Long projectLeaderUserId;
    private String projectStatus;
    private LocalDate startDate;
    private LocalDate endDate;
}

