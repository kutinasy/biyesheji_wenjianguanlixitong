package com.tenghui.dms.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class FileUploadResponse {
    private Long fileId;
    private String fileName;
    private String fileStatus;
}
