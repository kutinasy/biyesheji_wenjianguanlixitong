package com.tenghui.dms.controller;

import com.tenghui.dms.common.ApiResponse;
import com.tenghui.dms.common.BusinessException;
import com.tenghui.dms.common.ErrorCodes;
import com.tenghui.dms.common.SecurityUtils;
import com.tenghui.dms.common.TraceIdContext;
import com.tenghui.dms.dto.CollabCreateRequest;
import com.tenghui.dms.dto.PageData;
import com.tenghui.dms.dto.ReviewRequest;
import com.tenghui.dms.entity.DocCollabRequest;
import com.tenghui.dms.service.CollabService;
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
@RequestMapping("/api/v1/collabs")
@RequiredArgsConstructor
public class CollabController {

    private final CollabService collabService;

    @PostMapping
    @PreAuthorize("hasAuthority('collab:create')")
    public ApiResponse<DocCollabRequest> create(@Valid @RequestBody CollabCreateRequest request) {
        return ApiResponse.success(collabService.create(request, SecurityUtils.currentUserId()), TraceIdContext.get());
    }

    @GetMapping
    @PreAuthorize("hasAuthority('collab:view')")
    public ApiResponse<PageData<DocCollabRequest>> list(@RequestParam(defaultValue = "1") long pageNo,
                                                        @RequestParam(defaultValue = "20") long pageSize,
                                                        @RequestParam(required = false) String status,
                                                        @RequestParam(defaultValue = "true") boolean mine) {
        if (!mine && !canViewAllWorkflow()) {
            throw new BusinessException(ErrorCodes.FORBIDDEN, "无权限查看全量协同请求");
        }
        Long currentUserId = mine ? SecurityUtils.currentUserId() : null;
        return ApiResponse.success(collabService.list(pageNo, pageSize, currentUserId, status), TraceIdContext.get());
    }

    @PostMapping("/{id}/process")
    @PreAuthorize("hasAuthority('collab:view')")
    public ApiResponse<DocCollabRequest> process(@PathVariable("id") Long id,
                                                 @Valid @RequestBody Map<String, String> body) {
        ReviewRequest request = new ReviewRequest();
        request.setId(id);
        request.setAction(body.get("action"));
        request.setComment(body.get("comment"));
        return ApiResponse.success(collabService.process(request, SecurityUtils.currentUserId(), canManageAllWorkflow()), TraceIdContext.get());
    }

    private boolean canViewAllWorkflow() {
        return canManageAllWorkflow();
    }

    private boolean canManageAllWorkflow() {
        return SecurityUtils.hasAuthority("admin:user:manage");
    }
}
