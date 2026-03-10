package com.tenghui.dms.dto;

import java.util.List;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class LoginResponse {
    private Long userId;
    private String username;
    private String displayName;
    private List<String> roles;
    private List<String> permissions;
    private String accessToken;
    private String refreshToken;
}
