package com.tenghui.dms.dto;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class AdminUserView {
    private Long id;
    private String username;
    private String displayName;
    private String email;
    private String phone;
    private Long departmentId;
    private String departmentName;
    private Long roleId;
    private String roleName;
    private String accountStatus;
    private LocalDateTime lastLoginAt;
    private LocalDateTime createdAt;
}
