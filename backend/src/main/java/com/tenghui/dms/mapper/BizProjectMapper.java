package com.tenghui.dms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tenghui.dms.dto.IdNameOption;
import com.tenghui.dms.entity.BizProject;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface BizProjectMapper extends BaseMapper<BizProject> {

    @Select("""
        SELECT
            id AS id,
            project_name AS name
        FROM biz_project
        WHERE project_status = 'ACTIVE'
        ORDER BY id ASC
        """)
    List<IdNameOption> findProjectOptions();
}
