package com.tenghui.dms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("ops_backup_record")
public class OpsBackupRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String backupName;
    private String backupPath;
    private Integer includeStorageFlag;
    private Integer includeDbFlag;
    private String backupStatus;
    private String remark;
    private Long createdBy;
    private LocalDateTime createdAt;
}
