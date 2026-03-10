package com.tenghui.dms.controller;

import com.tenghui.dms.common.ApiResponse;
import com.tenghui.dms.common.BusinessException;
import com.tenghui.dms.common.ErrorCodes;
import com.tenghui.dms.common.SecurityUtils;
import com.tenghui.dms.common.TraceIdContext;
import com.tenghui.dms.dto.PageData;
import com.tenghui.dms.dto.ReviewRequest;
import com.tenghui.dms.dto.ShareApplyRequest;
import com.tenghui.dms.dto.UserOption;
import com.tenghui.dms.entity.DocShareRequest;
import com.tenghui.dms.service.ShareService;
import jakarta.validation.Valid;
import java.util.List;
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
@RequestMapping("/api/v1/shares")
@RequiredArgsConstructor
public class ShareController {

    private final ShareService shareService;

    @PostMapping("/apply")
    @PreAuthorize("hasAuthority('share:apply')")
    public ApiResponse<DocShareRequest> apply(@Valid @RequestBody ShareApplyRequest request) {
        return ApiResponse.success(shareService.apply(request, SecurityUtils.currentUserId()), TraceIdContext.get());
    }

    @GetMapping
    @PreAuthorize("hasAuthority('share:review') or hasAuthority('share:apply')")
    public ApiResponse<PageData<DocShareRequest>> list(@RequestParam(defaultValue = "1") long pageNo,
                                                        @RequestParam(defaultValue = "20") long pageSize,
                                                        @RequestParam(required = false) String status,
                                                        @RequestParam(defaultValue = "true") boolean mine) {
        if (!mine && !canViewAllWorkflow()) {
            throw new BusinessException(ErrorCodes.FORBIDDEN, "无权限查看全量共享申请");
        }
        Long currentUserId = mine ? SecurityUtils.currentUserId() : null;
        return ApiResponse.success(shareService.list(pageNo, pageSize, currentUserId, status), TraceIdContext.get());
    }

    @GetMapping("/reviewers")
    @PreAuthorize("hasAuthority('share:review') or hasAuthority('share:apply')")
    public ApiResponse<List<UserOption>> reviewers() {
        return ApiResponse.success(shareService.reviewers(), TraceIdContext.get());
    }

    @PostMapping("/{id}/review")
    @PreAuthorize("hasAuthority('share:review')")
    public ApiResponse<DocShareRequest> review(@PathVariable("id") Long id, @Valid @RequestBody Map<String, String> body) {
        ReviewRequest reviewRequest = new ReviewRequest();
        reviewRequest.setId(id);
        reviewRequest.setAction(body.get("action"));
        reviewRequest.setComment(body.get("comment"));
        return ApiResponse.success(shareService.review(reviewRequest, SecurityUtils.currentUserId(), canManageAllWorkflow()), TraceIdContext.get());
    }

    private boolean canViewAllWorkflow() {
        return canManageAllWorkflow();
    }

    private boolean canManageAllWorkflow() {
        return SecurityUtils.hasAuthority("admin:user:manage");
    }
}
