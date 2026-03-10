package com.tenghui.dms.service;

import com.tenghui.dms.common.SecurityUtils;
import com.tenghui.dms.entity.SysUser;
import com.tenghui.dms.mapper.ReportMapper;
import com.tenghui.dms.mapper.SysUserMapper;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final ReportMapper reportMapper;
    private final SysUserMapper userMapper;

    public Map<String, Object> departmentReport() {
        Map<String, Object> result = new HashMap<>();
        if (isSystemAdmin()) {
            result.put("summary", reportMapper.querySystemSummary());
            result.put("departmentStats", reportMapper.queryDepartmentFileStats());
            return result;
        }
        if (SecurityUtils.hasAuthority("ROLE_DEPT_LEADER")) {
            Long departmentId = currentDepartmentId();
            if (departmentId == null) {
                result.put("summary", Map.of("totalFiles", 0, "lockedFiles", 0, "recentUpload", 0));
                result.put("departmentStats", List.of());
                return result;
            }
            result.put("summary", reportMapper.querySystemSummaryByDepartment(departmentId));
            result.put("departmentStats", reportMapper.queryDepartmentFileStatsByDepartment(departmentId));
            return result;
        }
        result.put("summary", reportMapper.querySystemSummary());
        result.put("departmentStats", reportMapper.queryDepartmentFileStats());
        return result;
    }

    public Map<String, Object> projectReport() {
        Map<String, Object> result = new HashMap<>();
        if (isSystemAdmin()) {
            result.put("summary", reportMapper.querySystemSummary());
            result.put("projectStats", reportMapper.queryProjectFileStats());
            return result;
        }
        if (SecurityUtils.hasAuthority("ROLE_PROJECT_LEADER")) {
            Long userId = SecurityUtils.currentUserId();
            if (userId == null) {
                result.put("summary", Map.of("totalFiles", 0, "lockedFiles", 0, "recentUpload", 0));
                result.put("projectStats", List.of());
                return result;
            }
            result.put("summary", reportMapper.querySystemSummaryByLeader(userId));
            result.put("projectStats", reportMapper.queryProjectFileStatsByLeader(userId));
            return result;
        }
        result.put("summary", reportMapper.querySystemSummary());
        result.put("projectStats", reportMapper.queryProjectFileStats());
        return result;
    }

    public Map<String, Object> securityReport() {
        return reportMapper.querySystemSummary();
    }

    public Map<String, Object> progressReport() {
        Map<String, Object> result = new HashMap<>();
        if (!isSystemAdmin() && SecurityUtils.hasAuthority("ROLE_PROJECT_LEADER")) {
            Long userId = SecurityUtils.currentUserId();
            if (userId == null) {
                result.put("approvalProgress", List.of());
                result.put("shareProgress", List.of());
                result.put("collabProgress", List.of());
                result.put("feedbackProgress", List.of());
                return result;
            }
            result.put("approvalProgress", reportMapper.queryApprovalProgressByLeader(userId));
            result.put("shareProgress", reportMapper.queryShareProgressByLeader(userId));
            result.put("collabProgress", reportMapper.queryCollabProgressByLeader(userId));
            result.put("feedbackProgress", reportMapper.queryFeedbackProgressByLeader(userId));
            return result;
        }
        result.put("approvalProgress", reportMapper.queryApprovalProgress());
        result.put("shareProgress", reportMapper.queryShareProgress());
        result.put("collabProgress", reportMapper.queryCollabProgress());
        result.put("feedbackProgress", reportMapper.queryFeedbackProgress());
        return result;
    }

    private Long currentDepartmentId() {
        Long userId = SecurityUtils.currentUserId();
        if (userId == null) {
            return null;
        }
        SysUser user = userMapper.selectById(userId);
        return user == null ? null : user.getDepartmentId();
    }

    private boolean isSystemAdmin() {
        return SecurityUtils.hasAuthority("ROLE_SYS_ADMIN") || SecurityUtils.hasAuthority("admin:user:manage");
    }
}
