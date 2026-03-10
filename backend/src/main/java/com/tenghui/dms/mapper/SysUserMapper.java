package com.tenghui.dms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tenghui.dms.dto.UserOption;
import com.tenghui.dms.entity.SysUser;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    @Select("""
        SELECT r.role_code
        FROM sys_role r
        JOIN sys_user_role ur ON ur.role_id = r.id
        WHERE ur.user_id = #{userId}
        """)
    List<String> findRoleCodes(@Param("userId") Long userId);

    @Select("""
        SELECT r.role_name
        FROM sys_role r
        JOIN sys_user_role ur ON ur.role_id = r.id
        WHERE ur.user_id = #{userId}
        """)
    List<String> findRoleNames(@Param("userId") Long userId);

    @Select("""
        SELECT DISTINCT p.permission_code
        FROM sys_permission p
        JOIN sys_role_permission rp ON rp.permission_id = p.id
        JOIN sys_user_role ur ON ur.role_id = rp.role_id
        WHERE ur.user_id = #{userId}
        """)
    List<String> findPermissionCodes(@Param("userId") Long userId);

    @Select("""
        SELECT DISTINCT
            u.id AS id,
            u.username AS username,
            u.display_name AS displayName
        FROM sys_user u
        JOIN sys_user_role ur ON ur.user_id = u.id
        JOIN sys_role_permission rp ON rp.role_id = ur.role_id
        JOIN sys_permission p ON p.id = rp.permission_id
        WHERE u.account_status = 'ENABLED'
          AND p.permission_code = 'share:review'
        ORDER BY u.id ASC
        """)
    List<UserOption> findShareReviewers();

    @Select("""
        SELECT
            id AS id,
            username AS username,
            display_name AS displayName
        FROM sys_user
        WHERE account_status = 'ENABLED'
        ORDER BY id ASC
        """)
    List<UserOption> findEnabledUsers();
}
