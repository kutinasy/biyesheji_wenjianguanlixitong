package com.tenghui.dms.controller;

import com.tenghui.dms.common.ApiResponse;
import com.tenghui.dms.common.SecurityUtils;
import com.tenghui.dms.common.TraceIdContext;
import com.tenghui.dms.dto.BackupCreateRequest;
import com.tenghui.dms.dto.BackupRemarkUpdateRequest;
import com.tenghui.dms.dto.BackupRestoreRequest;
import com.tenghui.dms.dto.PageData;
import com.tenghui.dms.entity.OpsBackupRecord;
import com.tenghui.dms.service.OpsService;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ops")
@RequiredArgsConstructor
public class OpsController {

    private final OpsService opsService;

    @PostMapping("/backup/create")
    @PreAuthorize("hasAuthority('admin:backup:execute')")
    public ApiResponse<OpsBackupRecord> createBackup(@RequestBody(required = false) BackupCreateRequest request) {
        BackupCreateRequest realRequest = request == null ? new BackupCreateRequest() : request;
        return ApiResponse.success(opsService.createBackup(realRequest, SecurityUtils.currentUserId()), TraceIdContext.get());
    }

    @PostMapping("/backup/restore")
    @PreAuthorize("hasAuthority('admin:backup:execute')")
    public ApiResponse<Map<String, Object>> restore(@Valid @RequestBody BackupRestoreRequest request) {
        return ApiResponse.success(opsService.restoreBackup(request, SecurityUtils.currentUserId()), TraceIdContext.get());
    }

    @PostMapping("/backup/{id}/remark")
    @PreAuthorize("hasAuthority('admin:backup:execute')")
    public ApiResponse<OpsBackupRecord> updateRemark(@PathVariable("id") Long id,
                                                     @RequestBody(required = false) BackupRemarkUpdateRequest request) {
        String remark = request == null ? null : request.getRemark();
        return ApiResponse.success(opsService.updateBackupRemark(id, remark), TraceIdContext.get());
    }

    @GetMapping("/backup/records")
    @PreAuthorize("hasAuthority('admin:backup:execute')")
    public ApiResponse<PageData<OpsBackupRecord>> records(@RequestParam(defaultValue = "1") long pageNo,
                                                          @RequestParam(defaultValue = "20") long pageSize) {
        return ApiResponse.success(opsService.listBackupRecords(pageNo, pageSize), TraceIdContext.get());
    }

    @GetMapping("/storage/usage")
    @PreAuthorize("hasAuthority('admin:backup:execute')")
    public ApiResponse<Map<String, Object>> storageUsage() {
        return ApiResponse.success(opsService.storageUsage(), TraceIdContext.get());
    }
}
