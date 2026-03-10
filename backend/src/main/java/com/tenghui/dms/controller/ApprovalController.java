package com.tenghui.dms.controller;

import com.tenghui.dms.common.ApiResponse;
import com.tenghui.dms.common.BusinessException;
import com.tenghui.dms.common.ErrorCodes;
import com.tenghui.dms.common.SecurityUtils;
import com.tenghui.dms.common.TraceIdContext;
import com.tenghui.dms.dto.PageData;
import com.tenghui.dms.dto.ReviewRequest;
import com.tenghui.dms.entity.DocApprovalTask;
import com.tenghui.dms.service.ApprovalService;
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
@RequestMapping("/api/v1/approvals")
@RequiredArgsConstructor
public class ApprovalController {

    private final ApprovalService approvalService;

    @GetMapping("/tasks")
    @PreAuthorize("hasAuthority('approval:view')")
    public ApiResponse<PageData<DocApprovalTask>> tasks(@RequestParam(defaultValue = "1") long pageNo,
                                                         @RequestParam(defaultValue = "20") long pageSize,
                                                         @RequestParam(required = false) String status,
                                                         @RequestParam(defaultValue = "true") boolean mine) {
        if (!mine && !canViewAllWorkflow()) {
            throw new BusinessException(ErrorCodes.FORBIDDEN, "无权限查看全量审批任务");
        }
        Long assigneeUserId = mine ? SecurityUtils.currentUserId() : null;
        return ApiResponse.success(approvalService.tasks(pageNo, pageSize, assigneeUserId, status), TraceIdContext.get());
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('approval:review')")
    public ApiResponse<DocApprovalTask> approve(@PathVariable("id") Long id, @RequestBody(required = false) Map<String, String> body) {
        ReviewRequest request = new ReviewRequest();
        request.setId(id);
        request.setAction("APPROVE");
        request.setComment(body == null ? null : body.get("comment"));
        return ApiResponse.success(approvalService.review(request, SecurityUtils.currentUserId(), canManageAllWorkflow()), TraceIdContext.get());
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('approval:review')")
    public ApiResponse<DocApprovalTask> reject(@PathVariable("id") Long id, @Valid @RequestBody Map<String, String> body) {
        ReviewRequest request = new ReviewRequest();
        request.setId(id);
        request.setAction("REJECT");
        request.setComment(body.get("comment"));
        return ApiResponse.success(approvalService.review(request, SecurityUtils.currentUserId(), canManageAllWorkflow()), TraceIdContext.get());
    }

    private boolean canViewAllWorkflow() {
        return canManageAllWorkflow();
    }

    private boolean canManageAllWorkflow() {
        return SecurityUtils.hasAuthority("admin:user:manage");
    }
}
