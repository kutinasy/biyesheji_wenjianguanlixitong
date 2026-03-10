package com.tenghui.dms.controller;

import com.tenghui.dms.common.ApiResponse;
import com.tenghui.dms.common.TraceIdContext;
import com.tenghui.dms.dto.LoginRoleOption;
import com.tenghui.dms.dto.LoginRequest;
import com.tenghui.dms.dto.LoginResponse;
import com.tenghui.dms.dto.PasswordChangeRequest;
import com.tenghui.dms.dto.ProfileUpdateRequest;
import com.tenghui.dms.dto.RefreshRequest;
import com.tenghui.dms.dto.UserProfileResponse;
import com.tenghui.dms.security.JwtUserPrincipal;
import com.tenghui.dms.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpServletRequest) {
        return ApiResponse.success(authService.login(request, httpServletRequest), TraceIdContext.get());
    }

    @GetMapping("/login-roles")
    public ApiResponse<List<LoginRoleOption>> loginRoles() {
        return ApiResponse.success(authService.loginRoles(), TraceIdContext.get());
    }

    @PostMapping("/refresh")
    public ApiResponse<LoginResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ApiResponse.success(authService.refresh(request.getRefreshToken()), TraceIdContext.get());
    }

    @PostMapping("/logout")
    public ApiResponse<Map<String, Object>> logout() {
        return ApiResponse.success(Map.of("logout", true), TraceIdContext.get());
    }

    @GetMapping("/me")
    public ApiResponse<UserProfileResponse> me(@AuthenticationPrincipal JwtUserPrincipal principal) {
        return ApiResponse.success(authService.me(principal), TraceIdContext.get());
    }

    @PutMapping("/profile")
    public ApiResponse<UserProfileResponse> updateProfile(@AuthenticationPrincipal JwtUserPrincipal principal,
                                                          @Valid @RequestBody ProfileUpdateRequest request) {
        return ApiResponse.success(authService.updateProfile(principal, request), TraceIdContext.get());
    }

    @PostMapping("/change-password")
    public ApiResponse<Void> changePassword(@AuthenticationPrincipal JwtUserPrincipal principal,
                                            @Valid @RequestBody PasswordChangeRequest request) {
        authService.changePassword(principal, request);
        return ApiResponse.success(null, TraceIdContext.get());
    }
}
