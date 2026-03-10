package com.tenghui.dms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("log_login")
public class LogLogin {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    private Integer successFlag;
    private String requestIp;
    private String userAgent;
    private String message;
    private LocalDateTime createdAt;
}
