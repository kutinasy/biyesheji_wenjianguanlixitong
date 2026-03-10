package com.tenghui.dms.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

@Data
public class FileSearchRequest extends PageQuery {
    private Long departmentId;
    private Long projectId;
    private Long categoryId;
    private String fileName;
    private String tags;
    private Integer topFlag;
    private Integer markFlag;
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private java.time.LocalDate startDate;
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private java.time.LocalDate endDate;
    private String fileStatus;
}
