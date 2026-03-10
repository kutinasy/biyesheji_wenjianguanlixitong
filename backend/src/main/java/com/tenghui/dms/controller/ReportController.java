package com.tenghui.dms.controller;

import com.tenghui.dms.common.ApiResponse;
import com.tenghui.dms.common.TraceIdContext;
import com.tenghui.dms.service.ReportService;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/department")
    @PreAuthorize("hasAuthority('report:department')")
    public ApiResponse<Map<String, Object>> department() {
        return ApiResponse.success(reportService.departmentReport(), TraceIdContext.get());
    }

    @GetMapping("/project")
    @PreAuthorize("hasAuthority('report:project')")
    public ApiResponse<Map<String, Object>> project() {
        return ApiResponse.success(reportService.projectReport(), TraceIdContext.get());
    }

    @GetMapping("/security")
    @PreAuthorize("hasAuthority('report:security')")
    public ApiResponse<Map<String, Object>> security() {
        return ApiResponse.success(reportService.securityReport(), TraceIdContext.get());
    }

    @GetMapping("/progress")
    @PreAuthorize("hasAuthority('report:project')")
    public ApiResponse<Map<String, Object>> progress() {
        return ApiResponse.success(reportService.progressReport(), TraceIdContext.get());
    }
}
