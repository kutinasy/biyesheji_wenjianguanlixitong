package com.tenghui.dms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tenghui.dms.common.BusinessException;
import com.tenghui.dms.common.ErrorCodes;
import com.tenghui.dms.common.PageGuard;
import com.tenghui.dms.dto.AdminUserView;
import com.tenghui.dms.dto.PageData;
import com.tenghui.dms.dto.UserCreateRequest;
import com.tenghui.dms.dto.UserUpdateRequest;
import com.tenghui.dms.entity.BizProject;
import com.tenghui.dms.entity.OrgDepartment;
import com.tenghui.dms.entity.SysPermission;
import com.tenghui.dms.entity.SysRole;
import com.tenghui.dms.entity.SysRolePermission;
import com.tenghui.dms.entity.SysUser;
import com.tenghui.dms.entity.SysUserRole;
import com.tenghui.dms.mapper.BizProjectMapper;
import com.tenghui.dms.mapper.OrgDepartmentMapper;
import com.tenghui.dms.mapper.SysPermissionMapper;
import com.tenghui.dms.mapper.SysRoleMapper;
import com.tenghui.dms.mapper.SysRolePermissionMapper;
import com.tenghui.dms.mapper.SysUserMapper;
import com.tenghui.dms.mapper.SysUserRoleMapper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysPermissionMapper permissionMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final OrgDepartmentMapper departmentMapper;
    private final BizProjectMapper projectMapper;
    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;

    public PageData<AdminUserView> listUsers(long pageNo, long pageSize, String keyword,
                                             Long departmentId, Long roleId, String accountStatus) {
        PageGuard.validate(pageNo, pageSize);

        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            String q = keyword.trim();
            wrapper.and(w -> w.like(SysUser::getUsername, q).or().like(SysUser::getDisplayName, q));
        }
        if (departmentId != null) {
            wrapper.eq(SysUser::getDepartmentId, departmentId);
        }
        if (accountStatus != null && !accountStatus.isBlank()) {
            wrapper.eq(SysUser::getAccountStatus, normalizeStatus(accountStatus));
        }
        if (roleId != null) {
            validateRole(roleId);
            wrapper.inSql(SysUser::getId, "SELECT user_id FROM sys_user_role WHERE role_id = " + roleId);
        }
        wrapper.orderByDesc(SysUser::getCreatedAt);

        Page<SysUser> page = userMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        List<SysUser> users = page.getRecords();
        if (users.isEmpty()) {
            return PageData.<AdminUserView>builder()
                .total(page.getTotal())
                .pageNo(page.getCurrent())
                .pageSize(page.getSize())
                .records(List.of())
                .build();
        }

        Set<Long> userIds = users.stream().map(SysUser::getId).collect(Collectors.toSet());
        Set<Long> deptIds = users.stream()
            .map(SysUser::getDepartmentId)
            .filter(id -> id != null && id > 0)
            .collect(Collectors.toSet());

        List<SysUserRole> userRoles = userRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>().in(SysUserRole::getUserId, userIds));
        Map<Long, Long> userRoleIdMap = new HashMap<>();
        Set<Long> roleIds = new HashSet<>();
        for (SysUserRole ur : userRoles) {
            if (!userRoleIdMap.containsKey(ur.getUserId())) {
                userRoleIdMap.put(ur.getUserId(), ur.getRoleId());
            }
            roleIds.add(ur.getRoleId());
        }

        Map<Long, OrgDepartment> deptMap = departmentMapper.selectBatchIds(deptIds).stream()
            .collect(Collectors.toMap(OrgDepartment::getId, d -> d));
        Map<Long, SysRole> roleMap = roleMapper.selectBatchIds(roleIds).stream()
            .collect(Collectors.toMap(SysRole::getId, r -> r));

        List<AdminUserView> records = users.stream().map(user -> {
            AdminUserView view = new AdminUserView();
            view.setId(user.getId());
            view.setUsername(user.getUsername());
            view.setDisplayName(user.getDisplayName());
            view.setEmail(user.getEmail());
            view.setPhone(user.getPhone());
            view.setDepartmentId(user.getDepartmentId());
            OrgDepartment dept = deptMap.get(user.getDepartmentId());
            if (dept != null) {
                view.setDepartmentName(dept.getDepartmentName());
            }
            Long mappedRoleId = userRoleIdMap.get(user.getId());
            view.setRoleId(mappedRoleId);
            SysRole role = roleMap.get(mappedRoleId);
            if (role != null) {
                view.setRoleName(role.getRoleName());
            }
            view.setAccountStatus(user.getAccountStatus());
            view.setLastLoginAt(user.getLastLoginAt());
            view.setCreatedAt(user.getCreatedAt());
            return view;
        }).toList();

        return PageData.<AdminUserView>builder()
            .total(page.getTotal())
            .pageNo(page.getCurrent())
            .pageSize(page.getSize())
            .records(records)
            .build();
    }

    @Transactional
    public SysUser createUser(UserCreateRequest request) {
        SysUser exists = userMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, request.getUsername()));
        if (exists != null) {
            throw new BusinessException(ErrorCodes.CONFLICT, "用户名已存在");
        }
        validateDepartment(request.getDepartmentId());
        validateRole(request.getRoleId());

        SysUser user = new SysUser();
        user.setUsername(request.getUsername().trim());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setDisplayName(request.getDisplayName().trim());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setDepartmentId(request.getDepartmentId());
        user.setAccountStatus("ENABLED");
        userMapper.insert(user);

        setSingleRole(user.getId(), request.getRoleId());
        return user;
    }

    @Transactional
    public SysUser updateUser(Long userId, UserUpdateRequest request) {
        SysUser user = requireUser(userId);
        validateDepartment(request.getDepartmentId());
        validateRole(request.getRoleId());

        user.setDisplayName(request.getDisplayName().trim());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setDepartmentId(request.getDepartmentId());
        userMapper.updateById(user);

        setSingleRole(userId, request.getRoleId());
        return user;
    }

    @Transactional
    public SysUser updateUserStatus(Long userId, String accountStatus) {
        SysUser user = requireUser(userId);
        String normalized = normalizeStatus(accountStatus);
        user.setAccountStatus(normalized);
        userMapper.updateById(user);
        return user;
    }

    @Transactional
    public void resetPassword(Long userId, String newPassword) {
        SysUser user = requireUser(userId);
        if (newPassword == null || newPassword.isBlank()) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "新密码不能为空");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userMapper.updateById(user);
    }

    @Transactional
    public void deleteUser(Long userId) {
        requireUser(userId);

        Map<String, Long> refs = new LinkedHashMap<>();
        refs.put("文件上传记录", countRefs("SELECT COUNT(1) FROM doc_file WHERE upload_user_id = ?", userId));
        refs.put("文件版本记录", countRefs("SELECT COUNT(1) FROM doc_file_version WHERE created_by = ?", userId));
        refs.put("共享申请(申请人)", countRefs("SELECT COUNT(1) FROM doc_share_request WHERE applicant_user_id = ?", userId));
        refs.put("共享申请(审批人)", countRefs("SELECT COUNT(1) FROM doc_share_request WHERE reviewer_user_id = ?", userId));
        refs.put("审批任务(处理人)", countRefs("SELECT COUNT(1) FROM doc_approval_task WHERE assignee_user_id = ?", userId));
        refs.put("审批任务(发起人)", countRefs("SELECT COUNT(1) FROM doc_approval_task WHERE requester_user_id = ?", userId));
        refs.put("协同请求(发起人)", countRefs("SELECT COUNT(1) FROM doc_collab_request WHERE requester_user_id = ?", userId));
        refs.put("协同请求(目标人)", countRefs("SELECT COUNT(1) FROM doc_collab_request WHERE target_user_id = ?", userId));
        refs.put("客户反馈", countRefs("SELECT COUNT(1) FROM doc_feedback WHERE submitter_user_id = ?", userId));

        List<String> blockers = new ArrayList<>();
        for (Map.Entry<String, Long> entry : refs.entrySet()) {
            if (entry.getValue() != null && entry.getValue() > 0) {
                blockers.add(entry.getKey() + " " + entry.getValue() + " 条");
            }
        }
        if (!blockers.isEmpty()) {
            throw new BusinessException(
                ErrorCodes.BAD_REQUEST,
                "该用户存在关联业务数据，无法删除。请先禁用账号。关联项：" + String.join("、", blockers)
            );
        }

        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        jdbcTemplate.update("UPDATE org_department SET leader_user_id = NULL WHERE leader_user_id = ?", userId);
        jdbcTemplate.update("UPDATE biz_project SET project_leader_user_id = NULL WHERE project_leader_user_id = ?", userId);
        jdbcTemplate.update("UPDATE ops_backup_record SET created_by = NULL WHERE created_by = ?", userId);
        userMapper.deleteById(userId);
    }

    public List<SysRole> listRoles() {
        return roleMapper.selectList(new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getId));
    }

    public List<SysPermission> listPermissions() {
        return permissionMapper.selectList(new LambdaQueryWrapper<SysPermission>().orderByAsc(SysPermission::getId));
    }

    public List<OrgDepartment> listDepartments() {
        return departmentMapper.selectList(new LambdaQueryWrapper<OrgDepartment>().orderByAsc(OrgDepartment::getId));
    }

    public List<BizProject> listProjects() {
        return projectMapper.selectList(new LambdaQueryWrapper<BizProject>().orderByAsc(BizProject::getId));
    }

    public List<Long> listRolePermissionIds(Long roleId) {
        validateRole(roleId);
        return rolePermissionMapper.selectList(
                new LambdaQueryWrapper<SysRolePermission>()
                    .eq(SysRolePermission::getRoleId, roleId)
                    .orderByAsc(SysRolePermission::getPermissionId)
            ).stream()
            .map(SysRolePermission::getPermissionId)
            .toList();
    }

    @Transactional
    public void updateRolePermissions(Long roleId, List<Long> permissionIds) {
        validateRole(roleId);
        Set<Long> normalized = permissionIds == null ? Set.of() : permissionIds.stream()
            .filter(id -> id != null && id > 0)
            .collect(Collectors.toCollection(LinkedHashSet::new));

        if (!normalized.isEmpty()) {
            int count = permissionMapper.selectBatchIds(normalized).size();
            if (count != normalized.size()) {
                throw new BusinessException(ErrorCodes.BAD_REQUEST, "Some permissions do not exist");
            }
        }

        rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>().eq(SysRolePermission::getRoleId, roleId));
        for (Long permissionId : normalized) {
            SysRolePermission mapping = new SysRolePermission();
            mapping.setRoleId(roleId);
            mapping.setPermissionId(permissionId);
            rolePermissionMapper.insert(mapping);
        }
    }

    @Transactional
    public OrgDepartment createDepartment(String departmentCode, String departmentName, Long leaderUserId) {
        String code = normalizeRequiredText(departmentCode, "departmentCode");
        String name = normalizeRequiredText(departmentName, "departmentName");
        ensureDepartmentCodeUnique(code, null);
        if (leaderUserId != null) {
            requireUser(leaderUserId);
        }

        OrgDepartment department = new OrgDepartment();
        department.setDepartmentCode(code);
        department.setDepartmentName(name);
        department.setLeaderUserId(leaderUserId);
        departmentMapper.insert(department);
        return department;
    }

    @Transactional
    public OrgDepartment updateDepartment(Long departmentId, String departmentCode, String departmentName, Long leaderUserId) {
        OrgDepartment department = requireDepartment(departmentId);
        String code = normalizeRequiredText(departmentCode, "departmentCode");
        String name = normalizeRequiredText(departmentName, "departmentName");
        ensureDepartmentCodeUnique(code, departmentId);
        if (leaderUserId != null) {
            requireUser(leaderUserId);
        }

        department.setDepartmentCode(code);
        department.setDepartmentName(name);
        department.setLeaderUserId(leaderUserId);
        departmentMapper.updateById(department);
        return department;
    }

    @Transactional
    public void deleteDepartment(Long departmentId) {
        requireDepartment(departmentId);
        if (countRefs("SELECT COUNT(1) FROM sys_user WHERE department_id = ?", departmentId) > 0) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "Department still has users");
        }
        if (countRefs("SELECT COUNT(1) FROM biz_project WHERE department_id = ?", departmentId) > 0) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "Department still has projects");
        }
        departmentMapper.deleteById(departmentId);
    }

    @Transactional
    public BizProject createProject(String projectCode, String projectName, Long departmentId,
                                    Long projectLeaderUserId, String projectStatus,
                                    java.time.LocalDate startDate, java.time.LocalDate endDate) {
        String code = normalizeRequiredText(projectCode, "projectCode");
        String name = normalizeRequiredText(projectName, "projectName");
        validateDepartment(departmentId);
        if (projectLeaderUserId != null) {
            requireUser(projectLeaderUserId);
        }
        ensureProjectCodeUnique(code, null);

        BizProject project = new BizProject();
        project.setProjectCode(code);
        project.setProjectName(name);
        project.setDepartmentId(departmentId);
        project.setProjectLeaderUserId(projectLeaderUserId);
        project.setProjectStatus(normalizeProjectStatus(projectStatus));
        project.setStartDate(startDate);
        project.setEndDate(endDate);
        projectMapper.insert(project);
        return project;
    }

    @Transactional
    public BizProject updateProject(Long projectId, String projectCode, String projectName, Long departmentId,
                                    Long projectLeaderUserId, String projectStatus,
                                    java.time.LocalDate startDate, java.time.LocalDate endDate) {
        BizProject project = requireProject(projectId);
        String code = normalizeRequiredText(projectCode, "projectCode");
        String name = normalizeRequiredText(projectName, "projectName");
        validateDepartment(departmentId);
        if (projectLeaderUserId != null) {
            requireUser(projectLeaderUserId);
        }
        ensureProjectCodeUnique(code, projectId);

        project.setProjectCode(code);
        project.setProjectName(name);
        project.setDepartmentId(departmentId);
        project.setProjectLeaderUserId(projectLeaderUserId);
        project.setProjectStatus(normalizeProjectStatus(projectStatus));
        project.setStartDate(startDate);
        project.setEndDate(endDate);
        projectMapper.updateById(project);
        return project;
    }

    @Transactional
    public void deleteProject(Long projectId) {
        requireProject(projectId);
        if (countRefs("SELECT COUNT(1) FROM doc_file WHERE project_id = ?", projectId) > 0) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "Project still has files");
        }
        if (countRefs("SELECT COUNT(1) FROM doc_collab_request WHERE project_id = ?", projectId) > 0) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "Project still has collaboration requests");
        }
        if (countRefs("SELECT COUNT(1) FROM doc_feedback WHERE project_id = ?", projectId) > 0) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "Project still has feedback records");
        }
        projectMapper.deleteById(projectId);
    }

    private SysUser requireUser(Long userId) {
        if (userId == null) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "用户ID不能为空");
        }
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCodes.NOT_FOUND, "用户不存在");
        }
        return user;
    }

    private void validateDepartment(Long departmentId) {
        if (departmentId == null || departmentMapper.selectById(departmentId) == null) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "部门不存在");
        }
    }

    private void validateRole(Long roleId) {
        if (roleId == null || roleMapper.selectById(roleId) == null) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "角色不存在");
        }
    }

    private OrgDepartment requireDepartment(Long departmentId) {
        if (departmentId == null) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "departmentId is required");
        }
        OrgDepartment department = departmentMapper.selectById(departmentId);
        if (department == null) {
            throw new BusinessException(ErrorCodes.NOT_FOUND, "Department does not exist");
        }
        return department;
    }

    private BizProject requireProject(Long projectId) {
        if (projectId == null) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "projectId is required");
        }
        BizProject project = projectMapper.selectById(projectId);
        if (project == null) {
            throw new BusinessException(ErrorCodes.NOT_FOUND, "Project does not exist");
        }
        return project;
    }

    private void ensureDepartmentCodeUnique(String departmentCode, Long excludeId) {
        LambdaQueryWrapper<OrgDepartment> query = new LambdaQueryWrapper<OrgDepartment>()
            .eq(OrgDepartment::getDepartmentCode, departmentCode);
        if (excludeId != null) {
            query.ne(OrgDepartment::getId, excludeId);
        }
        if (departmentMapper.selectCount(query) > 0) {
            throw new BusinessException(ErrorCodes.CONFLICT, "Department code already exists");
        }
    }

    private void ensureProjectCodeUnique(String projectCode, Long excludeId) {
        LambdaQueryWrapper<BizProject> query = new LambdaQueryWrapper<BizProject>()
            .eq(BizProject::getProjectCode, projectCode);
        if (excludeId != null) {
            query.ne(BizProject::getId, excludeId);
        }
        if (projectMapper.selectCount(query) > 0) {
            throw new BusinessException(ErrorCodes.CONFLICT, "Project code already exists");
        }
    }

    private String normalizeRequiredText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, fieldName + " is required");
        }
        return value.trim();
    }

    private String normalizeProjectStatus(String status) {
        String normalized = status == null ? "ACTIVE" : status.trim().toUpperCase(Locale.ROOT);
        if (!normalized.equals("ACTIVE") && !normalized.equals("INACTIVE") && !normalized.equals("CLOSED")) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "projectStatus only supports ACTIVE/INACTIVE/CLOSED");
        }
        return normalized;
    }

    private String normalizeStatus(String status) {
        String normalized = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
        if (!normalized.equals("ENABLED") && !normalized.equals("DISABLED") && !normalized.equals("LOCKED")) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "状态仅支持 ENABLED/DISABLED/LOCKED");
        }
        return normalized;
    }

    private void setSingleRole(Long userId, Long roleId) {
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(userId);
        userRole.setRoleId(roleId);
        userRoleMapper.insert(userRole);
    }

    private Long countRefs(String sql, Long userId) {
        Long count = jdbcTemplate.queryForObject(sql, Long.class, userId);
        return count == null ? 0L : count;
    }
}
