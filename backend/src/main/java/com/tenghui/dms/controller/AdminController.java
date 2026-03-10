package com.tenghui.dms.controller;

import com.tenghui.dms.common.ApiResponse;
import com.tenghui.dms.common.BusinessException;
import com.tenghui.dms.common.ErrorCodes;
import com.tenghui.dms.common.SecurityUtils;
import com.tenghui.dms.common.TraceIdContext;
import com.tenghui.dms.dto.AdminUserView;
import com.tenghui.dms.dto.DepartmentUpsertRequest;
import com.tenghui.dms.dto.PageData;
import com.tenghui.dms.dto.ProjectUpsertRequest;
import com.tenghui.dms.dto.RolePermissionUpdateRequest;
import com.tenghui.dms.dto.UserCreateRequest;
import com.tenghui.dms.dto.UserResetPasswordRequest;
import com.tenghui.dms.dto.UserStatusUpdateRequest;
import com.tenghui.dms.dto.UserUpdateRequest;
import com.tenghui.dms.entity.BizProject;
import com.tenghui.dms.entity.OrgDepartment;
import com.tenghui.dms.entity.SysPermission;
import com.tenghui.dms.entity.SysRole;
import com.tenghui.dms.entity.SysUser;
import com.tenghui.dms.service.AdminService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/users")
    @PreAuthorize("hasAuthority('admin:user:manage')")
    public ApiResponse<PageData<AdminUserView>> users(@RequestParam(defaultValue = "1") long pageNo,
                                                      @RequestParam(defaultValue = "20") long pageSize,
                                                      @RequestParam(required = false) String keyword,
                                                      @RequestParam(required = false) Long departmentId,
                                                      @RequestParam(required = false) Long roleId,
                                                      @RequestParam(required = false) String accountStatus) {
        return ApiResponse.success(
            adminService.listUsers(pageNo, pageSize, keyword, departmentId, roleId, accountStatus),
            TraceIdContext.get()
        );
    }

    @PostMapping("/users")
    @PreAuthorize("hasAuthority('admin:user:manage')")
    public ApiResponse<SysUser> createUser(@Valid @RequestBody UserCreateRequest request) {
        return ApiResponse.success(adminService.createUser(request), TraceIdContext.get());
    }

    @PutMapping("/users/{id}")
    @PreAuthorize("hasAuthority('admin:user:manage')")
    public ApiResponse<SysUser> updateUser(@PathVariable("id") Long id, @Valid @RequestBody UserUpdateRequest request) {
        return ApiResponse.success(adminService.updateUser(id, request), TraceIdContext.get());
    }

    @PostMapping("/users/{id}/status")
    @PreAuthorize("hasAuthority('admin:user:manage')")
    public ApiResponse<SysUser> updateUserStatus(@PathVariable("id") Long id,
                                                 @Valid @RequestBody UserStatusUpdateRequest request) {
        Long currentUserId = SecurityUtils.currentUserId();
        if (id != null && id.equals(currentUserId) && !"ENABLED".equalsIgnoreCase(request.getAccountStatus())) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "不能停用当前登录账号");
        }
        return ApiResponse.success(adminService.updateUserStatus(id, request.getAccountStatus()), TraceIdContext.get());
    }

    @PostMapping("/users/{id}/reset-password")
    @PreAuthorize("hasAuthority('admin:user:manage')")
    public ApiResponse<Void> resetPassword(@PathVariable("id") Long id,
                                           @Valid @RequestBody UserResetPasswordRequest request) {
        adminService.resetPassword(id, request.getNewPassword());
        return ApiResponse.success(null, TraceIdContext.get());
    }

    @DeleteMapping("/users/{id}")
    @PreAuthorize("hasAuthority('admin:user:manage')")
    public ApiResponse<Void> deleteUser(@PathVariable("id") Long id) {
        Long currentUserId = SecurityUtils.currentUserId();
        if (id != null && id.equals(currentUserId)) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "不能删除当前登录账号");
        }
        adminService.deleteUser(id);
        return ApiResponse.success(null, TraceIdContext.get());
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('admin:role:manage') or hasAuthority('admin:user:manage')")
    public ApiResponse<List<SysRole>> roles() {
        return ApiResponse.success(adminService.listRoles(), TraceIdContext.get());
    }

    @GetMapping("/permissions")
    @PreAuthorize("hasAuthority('admin:role:manage')")
    public ApiResponse<List<SysPermission>> permissions() {
        return ApiResponse.success(adminService.listPermissions(), TraceIdContext.get());
    }

    @GetMapping("/roles/{id}/permissions")
    @PreAuthorize("hasAuthority('admin:role:manage')")
    public ApiResponse<List<Long>> rolePermissions(@PathVariable("id") Long id) {
        return ApiResponse.success(adminService.listRolePermissionIds(id), TraceIdContext.get());
    }

    @PutMapping("/roles/{id}/permissions")
    @PreAuthorize("hasAuthority('admin:role:manage')")
    public ApiResponse<Void> updateRolePermissions(@PathVariable("id") Long id,
                                                   @RequestBody(required = false) RolePermissionUpdateRequest request) {
        adminService.updateRolePermissions(id, request == null ? List.of() : request.getPermissionIds());
        return ApiResponse.success(null, TraceIdContext.get());
    }

    @GetMapping("/departments")
    @PreAuthorize("hasAuthority('admin:dict:manage') or hasAuthority('report:department') or hasAuthority('admin:user:manage')")
    public ApiResponse<List<OrgDepartment>> departments() {
        return ApiResponse.success(adminService.listDepartments(), TraceIdContext.get());
    }

    @PostMapping("/departments")
    @PreAuthorize("hasAuthority('admin:dict:manage')")
    public ApiResponse<OrgDepartment> createDepartment(@Valid @RequestBody DepartmentUpsertRequest request) {
        return ApiResponse.success(
            adminService.createDepartment(request.getDepartmentCode(), request.getDepartmentName(), request.getLeaderUserId()),
            TraceIdContext.get()
        );
    }

    @PutMapping("/departments/{id}")
    @PreAuthorize("hasAuthority('admin:dict:manage')")
    public ApiResponse<OrgDepartment> updateDepartment(@PathVariable("id") Long id,
                                                       @Valid @RequestBody DepartmentUpsertRequest request) {
        return ApiResponse.success(
            adminService.updateDepartment(id, request.getDepartmentCode(), request.getDepartmentName(), request.getLeaderUserId()),
            TraceIdContext.get()
        );
    }

    @DeleteMapping("/departments/{id}")
    @PreAuthorize("hasAuthority('admin:dict:manage')")
    public ApiResponse<Void> deleteDepartment(@PathVariable("id") Long id) {
        adminService.deleteDepartment(id);
        return ApiResponse.success(null, TraceIdContext.get());
    }

    @GetMapping("/projects")
    @PreAuthorize("hasAuthority('admin:dict:manage') or hasAuthority('report:project') or hasAuthority('admin:user:manage')")
    public ApiResponse<List<BizProject>> projects() {
        return ApiResponse.success(adminService.listProjects(), TraceIdContext.get());
    }

    @PostMapping("/projects")
    @PreAuthorize("hasAuthority('admin:dict:manage')")
    public ApiResponse<BizProject> createProject(@Valid @RequestBody ProjectUpsertRequest request) {
        return ApiResponse.success(
            adminService.createProject(
                request.getProjectCode(),
                request.getProjectName(),
                request.getDepartmentId(),
                request.getProjectLeaderUserId(),
                request.getProjectStatus(),
                request.getStartDate(),
                request.getEndDate()
            ),
            TraceIdContext.get()
        );
    }

    @PutMapping("/projects/{id}")
    @PreAuthorize("hasAuthority('admin:dict:manage')")
    public ApiResponse<BizProject> updateProject(@PathVariable("id") Long id,
                                                 @Valid @RequestBody ProjectUpsertRequest request) {
        return ApiResponse.success(
            adminService.updateProject(
                id,
                request.getProjectCode(),
                request.getProjectName(),
                request.getDepartmentId(),
                request.getProjectLeaderUserId(),
                request.getProjectStatus(),
                request.getStartDate(),
                request.getEndDate()
            ),
            TraceIdContext.get()
        );
    }

    @DeleteMapping("/projects/{id}")
    @PreAuthorize("hasAuthority('admin:dict:manage')")
    public ApiResponse<Void> deleteProject(@PathVariable("id") Long id) {
        adminService.deleteProject(id);
        return ApiResponse.success(null, TraceIdContext.get());
    }
}
