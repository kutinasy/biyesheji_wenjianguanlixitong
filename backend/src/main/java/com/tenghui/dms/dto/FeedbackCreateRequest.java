package com.tenghui.dms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class FeedbackCreateRequest {
    @NotNull
    private Long projectId;
    private Long fileId;
    @NotBlank
    private String feedbackContent;
}
