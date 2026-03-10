package com.tenghui.dms.dto;

import lombok.Data;

@Data
public class BackupCreateRequest {
    private Boolean includeStorage = true;
    private Boolean includeDb = true;
    private String remark;
}
