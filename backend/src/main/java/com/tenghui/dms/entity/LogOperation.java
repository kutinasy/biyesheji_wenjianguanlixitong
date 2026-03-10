package com.tenghui.dms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("log_operation")
public class LogOperation {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String username;
    private String requestMethod;
    private String requestPath;
    private String requestIp;
    private Integer statusCode;
    private Integer successFlag;
    private Long durationMs;
    private String traceId;
    private LocalDateTime createdAt;
}
