package com.tenghui.dms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("org_department")
public class OrgDepartment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String departmentCode;
    private String departmentName;
    private Long leaderUserId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
