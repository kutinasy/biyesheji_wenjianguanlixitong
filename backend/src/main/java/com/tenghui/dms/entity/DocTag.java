package com.tenghui.dms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("doc_tag")
public class DocTag {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String tagName;
    private LocalDateTime createdAt;
}
