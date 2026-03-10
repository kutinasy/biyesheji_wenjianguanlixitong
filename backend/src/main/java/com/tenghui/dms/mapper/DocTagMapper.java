package com.tenghui.dms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tenghui.dms.entity.DocTag;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DocTagMapper extends BaseMapper<DocTag> {

    @Select("""
        SELECT DISTINCT tag_name
        FROM doc_tag
        ORDER BY tag_name ASC
        """)
    List<String> listTagNames();
}
