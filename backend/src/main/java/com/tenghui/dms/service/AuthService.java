package com.tenghui.dms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tenghui.dms.common.BusinessException;
import com.tenghui.dms.common.ErrorCodes;
import com.tenghui.dms.dto.LoginRoleOption;
import com.tenghui.dms.dto.LoginRequest;
import com.tenghui.dms.dto.LoginResponse;
import com.tenghui.dms.dto.PasswordChangeRequest;
import com.tenghui.dms.dto.ProfileUpdateRequest;
import com.tenghui.dms.dto.UserProfileResponse;
import com.tenghui.dms.entity.LogLogin;
import com.tenghui.dms.entity.OrgDepartment;
import com.tenghui.dms.entity.SysRole;
import com.tenghui.dms.entity.SysUser;
import com.tenghui.dms.mapper.LogLoginMapper;
import com.tenghui.dms.mapper.OrgDepartmentMapper;
import com.tenghui.dms.mapper.SysRoleMapper;
import com.tenghui.dms.mapper.SysUserMapper;
import com.tenghui.dms.security.JwtTokenProvider;
import com.tenghui.dms.security.JwtUserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper roleMapper;
    private final OrgDepartmentMapper orgDepartmentMapper;
    private final LogLoginMapper logLoginMapper;
    private final JwtTokenProvider jwtTokenProvider;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public LoginResponse login(LoginRequest request, HttpServletRequest httpServletRequest) {
        SysUser user = sysUserMapper.selectOne(
            new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, request.getUsername())
        );
        if (user == null) {
            recordLogin(request.getUsername(), 0, httpServletRequest, "user not found");
            throw new BusinessException(ErrorCodes.UNAUTHORIZED, "用户名或密码错误");
        }
        if (!"ENABLED".equals(user.getAccountStatus())) {
            recordLogin(request.getUsername(), 0, httpServletRequest, "account disabled");
            throw new BusinessException(ErrorCodes.FORBIDDEN, "账号不可用");
        }

        boolean matched = verifyAndUpgradePassword(user, request.getPassword());
        if (!matched) {
            recordLogin(request.getUsername(), 0, httpServletRequest, "invalid password");
            throw new BusinessException(ErrorCodes.UNAUTHORIZED, "用户名或密码错误");
        }

        List<String> roles = sysUserMapper.findRoleCodes(user.getId());
        if (roles == null || roles.size() != 1) {
            recordLogin(request.getUsername(), 0, httpServletRequest, "invalid role assignment");
            throw new BusinessException(ErrorCodes.FORBIDDEN, "Account role configuration is invalid");
        }
        String selectedRole = request.getSelectedRole().trim().toUpperCase(Locale.ROOT);
        String actualRole = roles.getFirst().trim().toUpperCase(Locale.ROOT);
        if (!selectedRole.equals(actualRole)) {
            recordLogin(request.getUsername(), 0, httpServletRequest, "selected role mismatch");
            throw new BusinessException(ErrorCodes.FORBIDDEN, "Selected role does not match account role");
        }
        List<String> permissions = normalizePermissions(roles, sysUserMapper.findPermissionCodes(user.getId()));
        String accessToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getUsername(), roles, permissions);
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getId(), user.getUsername());

        user.setLastLoginAt(LocalDateTime.now());
        sysUserMapper.updateById(user);
        recordLogin(user.getUsername(), 1, httpServletRequest, "login success");

        return LoginResponse.builder()
            .userId(user.getId())
            .username(user.getUsername())
            .displayName(user.getDisplayName())
            .roles(roles)
            .permissions(permissions)
            .accessToken(accessToken)
            .refreshToken(refreshToken)
            .build();
    }

    public LoginResponse refresh(String refreshToken) {
        Map<String, Object> info;
        try {
            if (!jwtTokenProvider.isRefreshToken(refreshToken)) {
                throw new BusinessException(ErrorCodes.UNAUTHORIZED, "refresh token invalid");
            }
            info = jwtTokenProvider.parseRefreshInfo(refreshToken);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ErrorCodes.UNAUTHORIZED, "refresh token invalid");
        }

        Long userId = (Long) info.get("uid");
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null || !"ENABLED".equals(user.getAccountStatus())) {
            throw new BusinessException(ErrorCodes.UNAUTHORIZED, "user invalid");
        }

        List<String> roles = sysUserMapper.findRoleCodes(user.getId());
        if (roles == null || roles.size() != 1) {
            throw new BusinessException(ErrorCodes.FORBIDDEN, "Account role configuration is invalid");
        }
        List<String> permissions = normalizePermissions(roles, sysUserMapper.findPermissionCodes(user.getId()));
        String accessToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getUsername(), roles, permissions);
        String newRefreshToken = jwtTokenProvider.generateRefreshToken(user.getId(), user.getUsername());
        return LoginResponse.builder()
            .userId(user.getId())
            .username(user.getUsername())
            .displayName(user.getDisplayName())
            .roles(roles)
            .permissions(permissions)
            .accessToken(accessToken)
            .refreshToken(newRefreshToken)
            .build();
    }

    public List<LoginRoleOption> loginRoles() {
        return roleMapper.selectList(
                new LambdaQueryWrapper<SysRole>()
                    .select(SysRole::getRoleCode, SysRole::getRoleName)
                    .orderByAsc(SysRole::getId)
            ).stream()
            .map(role -> {
                LoginRoleOption option = new LoginRoleOption();
                option.setRoleCode(role.getRoleCode());
                option.setRoleName(role.getRoleName());
                return option;
            })
            .toList();
    }

    public UserProfileResponse me(JwtUserPrincipal principal) {
        SysUser user = requireCurrentUser(principal);
        return buildUserProfile(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(JwtUserPrincipal principal, ProfileUpdateRequest request) {
        SysUser user = requireCurrentUser(principal);
        user.setDisplayName(request.getDisplayName().trim());
        user.setEmail(normalizeOptionalText(request.getEmail()));
        user.setPhone(normalizeOptionalText(request.getPhone()));
        sysUserMapper.updateById(user);
        return buildUserProfile(user);
    }

    @Transactional
    public void changePassword(JwtUserPrincipal principal, PasswordChangeRequest request) {
        SysUser user = requireCurrentUser(principal);
        if (!verifyAndUpgradePassword(user, request.getOldPassword())) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "旧密码错误");
        }
        if (request.getOldPassword().equals(request.getNewPassword())) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "新密码不能与旧密码相同");
        }
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        sysUserMapper.updateById(user);
    }

    private UserProfileResponse buildUserProfile(SysUser user) {
        List<String> roleCodes = sysUserMapper.findRoleCodes(user.getId());
        List<String> roleNames = sysUserMapper.findRoleNames(user.getId());
        List<String> permissions = normalizePermissions(roleCodes, sysUserMapper.findPermissionCodes(user.getId()));

        String departmentName = null;
        if (user.getDepartmentId() != null) {
            OrgDepartment department = orgDepartmentMapper.selectById(user.getDepartmentId());
            departmentName = department == null ? null : department.getDepartmentName();
        }

        return UserProfileResponse.builder()
            .userId(user.getId())
            .username(user.getUsername())
            .displayName(user.getDisplayName())
            .email(user.getEmail())
            .phone(user.getPhone())
            .departmentId(user.getDepartmentId())
            .departmentName(departmentName)
            .accountStatus(user.getAccountStatus())
            .lastLoginAt(user.getLastLoginAt())
            .createdAt(user.getCreatedAt())
            .roles(roleCodes)
            .roleNames(roleNames)
            .permissions(permissions)
            .build();
    }

    private List<String> normalizePermissions(List<String> roles, List<String> permissions) {
        Set<String> merged = new LinkedHashSet<>(permissions == null ? List.of() : permissions);
        if (roles != null && roles.contains("DEPT_LEADER")) {
            merged.add("file:mark");
        }
        return new ArrayList<>(merged);
    }

    private SysUser requireCurrentUser(JwtUserPrincipal principal) {
        if (principal == null || principal.userId() == null) {
            throw new BusinessException(ErrorCodes.UNAUTHORIZED, "登录状态无效");
        }
        SysUser user = sysUserMapper.selectById(principal.userId());
        if (user == null) {
            throw new BusinessException(ErrorCodes.UNAUTHORIZED, "用户不存在");
        }
        if (!"ENABLED".equalsIgnoreCase(user.getAccountStatus())) {
            throw new BusinessException(ErrorCodes.FORBIDDEN, "账号不可用");
        }
        return user;
    }

    private boolean verifyAndUpgradePassword(SysUser user, String rawPassword) {
        String stored = user.getPasswordHash();
        if (!StringUtils.hasText(stored)) {
            return false;
        }
        if (stored.startsWith("$2a$") || stored.startsWith("$2b$") || stored.startsWith("$2y$")) {
            return passwordEncoder.matches(rawPassword, stored);
        }
        boolean matched = rawPassword.equals(stored);
        if (matched) {
            user.setPasswordHash(passwordEncoder.encode(rawPassword));
            sysUserMapper.updateById(user);
        }
        return matched;
    }

    private String normalizeOptionalText(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    private void recordLogin(String username, int success, HttpServletRequest request, String message) {
        LogLogin login = new LogLogin();
        login.setUsername(username);
        login.setSuccessFlag(success);
        login.setRequestIp(request.getRemoteAddr());
        login.setUserAgent(request.getHeader("User-Agent"));
        login.setMessage(message);
        logLoginMapper.insert(login);
    }
}
