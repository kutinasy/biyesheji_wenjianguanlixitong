package com.tenghui.dms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tenghui.dms.dto.IdNameOption;
import com.tenghui.dms.entity.OrgDepartment;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface OrgDepartmentMapper extends BaseMapper<OrgDepartment> {

    @Select("""
        SELECT
            id AS id,
            department_name AS name
        FROM org_department
        ORDER BY id ASC
        """)
    List<IdNameOption> findDepartmentOptions();
}
