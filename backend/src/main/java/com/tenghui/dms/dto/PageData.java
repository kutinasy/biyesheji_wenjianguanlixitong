package com.tenghui.dms.dto;

import java.util.List;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PageData<T> {
    private long total;
    private long pageNo;
    private long pageSize;
    private List<T> records;
}
