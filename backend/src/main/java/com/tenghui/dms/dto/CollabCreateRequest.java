package com.tenghui.dms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CollabCreateRequest {
    @NotNull
    private Long projectId;
    @NotNull
    private Long targetUserId;
    @NotBlank
    private String requestType;
    @NotBlank
    private String content;
}
