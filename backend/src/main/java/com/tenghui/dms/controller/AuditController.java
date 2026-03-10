package com.tenghui.dms.controller;

import com.tenghui.dms.common.ApiResponse;
import com.tenghui.dms.common.BusinessException;
import com.tenghui.dms.common.ErrorCodes;
import com.tenghui.dms.common.SecurityUtils;
import com.tenghui.dms.common.TraceIdContext;
import com.tenghui.dms.dto.PageData;
import com.tenghui.dms.entity.LogDownload;
import com.tenghui.dms.entity.LogLogin;
import com.tenghui.dms.entity.LogOperation;
import com.tenghui.dms.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audits")
@RequiredArgsConstructor
public class AuditController {

    private final AuditService auditService;

    @GetMapping("/operations")
    @PreAuthorize("hasAuthority('audit:operation:view')")
    public ApiResponse<PageData<LogOperation>> operations(@RequestParam(defaultValue = "1") long pageNo,
                                                          @RequestParam(defaultValue = "20") long pageSize) {
        return ApiResponse.success(auditService.operationLogs(pageNo, pageSize), TraceIdContext.get());
    }

    @GetMapping("/downloads")
    @PreAuthorize("hasAuthority('audit:download:view') or hasAuthority('file:download')")
    public ApiResponse<PageData<LogDownload>> downloads(@RequestParam(defaultValue = "1") long pageNo,
                                                        @RequestParam(defaultValue = "20") long pageSize,
                                                        @RequestParam(defaultValue = "true") boolean mine) {
        boolean canViewAll = SecurityUtils.hasAuthority("audit:download:view");
        if (!mine && !canViewAll) {
            throw new BusinessException(ErrorCodes.FORBIDDEN, "No permission to view all download logs");
        }
        boolean mineOnly = mine || !canViewAll;
        return ApiResponse.success(
            auditService.downloadLogs(pageNo, pageSize, SecurityUtils.currentUserId(), mineOnly),
            TraceIdContext.get()
        );
    }

    @GetMapping("/logins")
    @PreAuthorize("hasAuthority('audit:login:view')")
    public ApiResponse<PageData<LogLogin>> logins(@RequestParam(defaultValue = "1") long pageNo,
                                                  @RequestParam(defaultValue = "20") long pageSize) {
        return ApiResponse.success(auditService.loginLogs(pageNo, pageSize), TraceIdContext.get());
    }
}
