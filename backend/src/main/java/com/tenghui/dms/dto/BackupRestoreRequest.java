package com.tenghui.dms.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class BackupRestoreRequest {

    @NotBlank(message = "backupName不能为空")
    private String backupName;
    private Boolean restoreDb = true;
    private Boolean restoreStorage = true;
}
