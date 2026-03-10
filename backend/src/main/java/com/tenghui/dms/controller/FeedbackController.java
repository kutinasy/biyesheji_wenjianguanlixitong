package com.tenghui.dms.controller;

import com.tenghui.dms.common.ApiResponse;
import com.tenghui.dms.common.BusinessException;
import com.tenghui.dms.common.ErrorCodes;
import com.tenghui.dms.common.SecurityUtils;
import com.tenghui.dms.common.TraceIdContext;
import com.tenghui.dms.dto.FeedbackCreateRequest;
import com.tenghui.dms.dto.PageData;
import com.tenghui.dms.dto.ReviewRequest;
import com.tenghui.dms.entity.DocFeedback;
import com.tenghui.dms.service.FeedbackService;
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
@RequestMapping("/api/v1/feedbacks")
@RequiredArgsConstructor
public class FeedbackController {

    private final FeedbackService feedbackService;

    @PostMapping
    @PreAuthorize("hasAuthority('feedback:create')")
    public ApiResponse<DocFeedback> create(@Valid @RequestBody FeedbackCreateRequest request) {
        return ApiResponse.success(feedbackService.create(request, SecurityUtils.currentUserId()), TraceIdContext.get());
    }

    @GetMapping
    @PreAuthorize("hasAuthority('feedback:view')")
    public ApiResponse<PageData<DocFeedback>> list(@RequestParam(defaultValue = "1") long pageNo,
                                                    @RequestParam(defaultValue = "20") long pageSize,
                                                    @RequestParam(required = false) Long projectId,
                                                    @RequestParam(required = false) String status,
                                                    @RequestParam(defaultValue = "true") boolean mine) {
        if (!mine && !canViewAllWorkflow()) {
            throw new BusinessException(ErrorCodes.FORBIDDEN, "无权限查看全量客户反馈");
        }
        Long currentUserId = mine ? SecurityUtils.currentUserId() : null;
        return ApiResponse.success(feedbackService.list(pageNo, pageSize, projectId, status, currentUserId), TraceIdContext.get());
    }

    @PostMapping("/{id}/process")
    @PreAuthorize("hasAuthority('feedback:view')")
    public ApiResponse<DocFeedback> process(@PathVariable("id") Long id,
                                            @Valid @RequestBody Map<String, String> body) {
        ReviewRequest request = new ReviewRequest();
        request.setId(id);
        request.setAction(body.get("action"));
        request.setComment(body.get("comment"));
        return ApiResponse.success(feedbackService.process(request, SecurityUtils.currentUserId(), canManageAllWorkflow()), TraceIdContext.get());
    }

    private boolean canViewAllWorkflow() {
        return canManageAllWorkflow();
    }

    private boolean canManageAllWorkflow() {
        return SecurityUtils.hasAuthority("admin:user:manage");
    }
}
