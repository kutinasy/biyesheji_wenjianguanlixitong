package com.tenghui.dms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tenghui.dms.entity.DocFile;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DocFileMapper extends BaseMapper<DocFile> {

    @Select("""
        SELECT DISTINCT tags
        FROM doc_file
        WHERE tags IS NOT NULL
          AND tags <> ''
        """)
    List<String> listRawTags();
}
