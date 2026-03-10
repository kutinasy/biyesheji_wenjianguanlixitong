package com.tenghui.dms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("doc_file_version")
public class DocFileVersion {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long fileId;
    private Integer versionNo;
    private String storagePath;
    private String storageName;
    private Long fileSize;
    private String originalFileName;
    private Long createdBy;
    private LocalDateTime createdAt;
}
