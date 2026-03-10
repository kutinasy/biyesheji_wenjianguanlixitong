package com.tenghui.dms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("doc_file")
public class DocFile {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String fileName;
    private String fileExt;
    private String mimeType;
    private Long fileSize;
    private String storagePath;
    private String storageName;
    private String fileHash;
    private String tags;
    private Long projectId;
    private Long categoryId;
    private Long uploadUserId;
    private String fileStatus;
    private Integer lockFlag;
    private Integer topFlag;
    private Integer markFlag;
    private String secretLevel;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @TableField(exist = false)
    private Integer physicalExists;
}
