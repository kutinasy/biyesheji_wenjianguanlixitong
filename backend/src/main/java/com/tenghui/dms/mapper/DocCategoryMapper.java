package com.tenghui.dms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tenghui.dms.dto.IdNameOption;
import com.tenghui.dms.entity.DocCategory;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DocCategoryMapper extends BaseMapper<DocCategory> {

    @Select("""
        SELECT
            id AS id,
            category_name AS name
        FROM doc_category
        ORDER BY sort_no ASC, id ASC
        """)
    List<IdNameOption> findCategoryOptions();
}
