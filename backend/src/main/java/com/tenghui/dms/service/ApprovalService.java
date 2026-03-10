package com.tenghui.dms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tenghui.dms.common.BusinessException;
import com.tenghui.dms.common.ErrorCodes;
import com.tenghui.dms.common.PageGuard;
import com.tenghui.dms.dto.PageData;
import com.tenghui.dms.dto.ReviewRequest;
import com.tenghui.dms.entity.DocApprovalTask;
import com.tenghui.dms.mapper.DocApprovalTaskMapper;
import java.time.LocalDateTime;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ApprovalService {

    private final DocApprovalTaskMapper approvalTaskMapper;
    private final FileService fileService;

    public PageData<DocApprovalTask> tasks(long pageNo, long pageSize, Long assigneeUserId, String status) {
        PageGuard.validate(pageNo, pageSize);
        LambdaQueryWrapper<DocApprovalTask> wrapper = new LambdaQueryWrapper<>();
        if (assigneeUserId != null) {
            wrapper.eq(DocApprovalTask::getAssigneeUserId, assigneeUserId);
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(DocApprovalTask::getApprovalStatus, status.trim().toUpperCase(Locale.ROOT));
        }
        wrapper.orderByDesc(DocApprovalTask::getCreatedAt);
        Page<DocApprovalTask> page = approvalTaskMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        return PageData.<DocApprovalTask>builder()
            .total(page.getTotal())
            .pageNo(page.getCurrent())
            .pageSize(page.getSize())
            .records(page.getRecords())
            .build();
    }

    @Transactional
    public DocApprovalTask review(ReviewRequest request, Long reviewerId, boolean allowAllManage) {
        if (request == null || request.getId() == null) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "审批参数不完整");
        }

        DocApprovalTask task = approvalTaskMapper.selectById(request.getId());
        if (task == null) {
            throw new BusinessException(ErrorCodes.NOT_FOUND, "审批任务不存在");
        }
        if (!"PENDING".equals(task.getApprovalStatus())) {
            throw new BusinessException(ErrorCodes.CONFLICT, "审批任务已处理，禁止重复提交");
        }
        if (!allowAllManage && !task.getAssigneeUserId().equals(reviewerId)) {
            throw new BusinessException(ErrorCodes.FORBIDDEN, "仅可处理分配给自己的审批任务");
        }

        if (request.getAction() == null || request.getAction().isBlank()) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "action 不能为空，且仅支持 APPROVE/REJECT");
        }
        String action = request.getAction().trim().toUpperCase(Locale.ROOT);
        if (!"APPROVE".equals(action) && !"REJECT".equals(action)) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "action 仅支持 APPROVE/REJECT");
        }

        task.setApprovalStatus("APPROVE".equals(action) ? "APPROVED" : "REJECTED");
        task.setReviewedComment(request.getComment());
        task.setReviewedAt(LocalDateTime.now());
        approvalTaskMapper.updateById(task);
        if ("APPROVE".equals(action)) {
            fileService.applyApprovedFileOperation(task);
        }
        return task;
    }
}
