package com.tenghui.dms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tenghui.dms.common.SecurityUtils;
import com.tenghui.dms.dto.IdNameOption;
import com.tenghui.dms.dto.UserOption;
import com.tenghui.dms.entity.BizProject;
import com.tenghui.dms.entity.SysUser;
import com.tenghui.dms.mapper.BizProjectMapper;
import com.tenghui.dms.mapper.DocCategoryMapper;
import com.tenghui.dms.mapper.OrgDepartmentMapper;
import com.tenghui.dms.mapper.SysUserMapper;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OptionService {

    private final BizProjectMapper bizProjectMapper;
    private final DocCategoryMapper docCategoryMapper;
    private final OrgDepartmentMapper orgDepartmentMapper;
    private final SysUserMapper sysUserMapper;

    public List<IdNameOption> projectOptions() {
        Long userId = SecurityUtils.currentUserId();
        if (SecurityUtils.hasAuthority("ROLE_SYS_ADMIN") || SecurityUtils.hasAuthority("admin:user:manage")) {
            return bizProjectMapper.findProjectOptions();
        }
        if (SecurityUtils.hasAuthority("ROLE_PROJECT_LEADER")) {
            return toOptions(bizProjectMapper.selectList(
                new LambdaQueryWrapper<BizProject>()
                    .eq(BizProject::getProjectLeaderUserId, userId)
                    .eq(BizProject::getProjectStatus, "ACTIVE")
                    .orderByAsc(BizProject::getId)
            ));
        }
        if (SecurityUtils.hasAuthority("ROLE_DEPT_LEADER") || SecurityUtils.hasAuthority("ROLE_PROJECT_LIAISON")) {
            SysUser user = userId == null ? null : sysUserMapper.selectById(userId);
            if (user == null || user.getDepartmentId() == null) {
                return List.of();
            }
            return toOptions(bizProjectMapper.selectList(
                new LambdaQueryWrapper<BizProject>()
                    .eq(BizProject::getDepartmentId, user.getDepartmentId())
                    .eq(BizProject::getProjectStatus, "ACTIVE")
                    .orderByAsc(BizProject::getId)
            ));
        }
        return bizProjectMapper.findProjectOptions();
    }

    public List<IdNameOption> categoryOptions() {
        return docCategoryMapper.findCategoryOptions();
    }

    public List<IdNameOption> departmentOptions() {
        return orgDepartmentMapper.findDepartmentOptions();
    }

    public List<UserOption> userOptions() {
        return sysUserMapper.findEnabledUsers();
    }

    private List<IdNameOption> toOptions(List<BizProject> projects) {
        return projects.stream().map(project -> {
            IdNameOption option = new IdNameOption();
            option.setId(project.getId());
            option.setName(project.getProjectName());
            return option;
        }).collect(Collectors.toList());
    }
}
