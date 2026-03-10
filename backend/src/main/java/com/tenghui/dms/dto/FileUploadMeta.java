package com.tenghui.dms.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class FileUploadMeta {
    @NotNull
    private Long projectId;
    @NotNull
    private Long categoryId;
    private String tags;
    private String secretLevel = "NORMAL";
}
