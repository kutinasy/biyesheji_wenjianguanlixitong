package com.tenghui.dms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("doc_share_request")
public class DocShareRequest {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long fileId;
    private Long applicantUserId;
    private Long reviewerUserId;
    private String reason;
    private String shareStatus;
    private LocalDateTime reviewedAt;
    private String reviewedComment;
    private LocalDateTime createdAt;
}
