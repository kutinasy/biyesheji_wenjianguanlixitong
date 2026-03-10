package com.tenghui.dms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ShareApplyRequest {
    @NotNull
    private Long fileId;
    @NotNull
    private Long reviewerUserId;
    @NotBlank
    private String reason;
}
