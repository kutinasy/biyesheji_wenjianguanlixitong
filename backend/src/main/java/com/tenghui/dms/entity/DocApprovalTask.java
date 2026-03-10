package com.tenghui.dms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("doc_approval_task")
public class DocApprovalTask {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String approvalType;
    private Long bizId;
    private String title;
    private Long assigneeUserId;
    private Long requesterUserId;
    private String approvalStatus;
    private LocalDateTime reviewedAt;
    private String reviewedComment;
    private LocalDateTime createdAt;
}
