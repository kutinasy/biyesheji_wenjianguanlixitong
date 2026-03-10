package com.tenghui.dms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("doc_collab_request")
public class DocCollabRequest {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long projectId;
    private Long requesterUserId;
    private Long targetUserId;
    private String requestType;
    private String content;
    private String processStatus;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
