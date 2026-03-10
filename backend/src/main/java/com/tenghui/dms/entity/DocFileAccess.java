package com.tenghui.dms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("doc_file_access")
public class DocFileAccess {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long fileId;
    private Long userId;
    private String grantType;
    private Long grantSourceId;
    private Long grantedBy;
    private LocalDateTime grantedAt;
    private Integer revokedFlag;
    private LocalDateTime revokedAt;
}
