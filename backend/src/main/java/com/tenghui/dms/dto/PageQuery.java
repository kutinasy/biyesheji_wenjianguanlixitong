package com.tenghui.dms.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class PageQuery {
    @Min(1)
    private long pageNo = 1;
    @Min(1)
    @Max(200)
    private long pageSize = 20;
    private String sortBy = "created_at";
    private String sortDir = "desc";
}
