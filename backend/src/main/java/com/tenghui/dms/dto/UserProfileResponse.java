package com.tenghui.dms.dto;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserProfileResponse {
    private Long userId;
    private String username;
    private String displayName;
    private String email;
    private String phone;
    private Long departmentId;
    private String departmentName;
    private String accountStatus;
    private LocalDateTime lastLoginAt;
    private LocalDateTime createdAt;
    private List<String> roles;
    private List<String> roleNames;
    private List<String> permissions;
}
