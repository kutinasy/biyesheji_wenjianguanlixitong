package com.tenghui.dms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tenghui.dms.common.BusinessException;
import com.tenghui.dms.common.ErrorCodes;
import com.tenghui.dms.common.PageGuard;
import com.tenghui.dms.dto.FeedbackCreateRequest;
import com.tenghui.dms.dto.PageData;
import com.tenghui.dms.dto.ReviewRequest;
import com.tenghui.dms.entity.DocFeedback;
import com.tenghui.dms.mapper.BizProjectMapper;
import com.tenghui.dms.mapper.DocFileMapper;
import com.tenghui.dms.mapper.DocFeedbackMapper;
import com.tenghui.dms.mapper.SysUserMapper;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FeedbackService {

    private final DocFeedbackMapper feedbackMapper;
    private final BizProjectMapper projectMapper;
    private final DocFileMapper fileMapper;
    private final SysUserMapper userMapper;

    public DocFeedback create(FeedbackCreateRequest request, Long submitterUserId) {
        if (request.getProjectId() == null || projectMapper.selectById(request.getProjectId()) == null) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "项目不存在");
        }
        if (request.getFileId() != null && fileMapper.selectById(request.getFileId()) == null) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "资料不存在");
        }
        if (submitterUserId == null || userMapper.selectById(submitterUserId) == null) {
            throw new BusinessException(ErrorCodes.UNAUTHORIZED, "提交人不存在或未登录");
        }
        DocFeedback feedback = new DocFeedback();
        feedback.setProjectId(request.getProjectId());
        feedback.setFileId(request.getFileId());
        feedback.setSubmitterUserId(submitterUserId);
        feedback.setFeedbackContent(request.getFeedbackContent());
        feedback.setProcessStatus("PENDING");
        feedbackMapper.insert(feedback);
        return feedback;
    }

    public PageData<DocFeedback> list(long pageNo, long pageSize, Long projectId, String status, Long currentUserId) {
        PageGuard.validate(pageNo, pageSize);
        LambdaQueryWrapper<DocFeedback> wrapper = new LambdaQueryWrapper<>();
        if (projectId != null) {
            wrapper.eq(DocFeedback::getProjectId, projectId);
        }
        if (currentUserId != null) {
            wrapper.eq(DocFeedback::getSubmitterUserId, currentUserId);
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(DocFeedback::getProcessStatus, status.trim().toUpperCase(Locale.ROOT));
        }
        wrapper.orderByDesc(DocFeedback::getCreatedAt);
        Page<DocFeedback> page = feedbackMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        return PageData.<DocFeedback>builder()
            .total(page.getTotal())
            .pageNo(page.getCurrent())
            .pageSize(page.getSize())
            .records(page.getRecords())
            .build();
    }

    @Transactional
    public DocFeedback process(ReviewRequest request, Long operatorUserId, boolean allowAllManage) {
        if (operatorUserId == null || userMapper.selectById(operatorUserId) == null) {
            throw new BusinessException(ErrorCodes.UNAUTHORIZED, "当前用户不存在或未登录");
        }
        if (request == null || request.getId() == null) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "反馈处理参数不完整");
        }
        if (request.getAction() == null || request.getAction().isBlank()) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "action 不能为空，且仅支持 DONE/REJECT");
        }

        DocFeedback feedback = feedbackMapper.selectById(request.getId());
        if (feedback == null) {
            throw new BusinessException(ErrorCodes.NOT_FOUND, "反馈记录不存在");
        }
        if (!"PENDING".equalsIgnoreCase(feedback.getProcessStatus())) {
            throw new BusinessException(ErrorCodes.CONFLICT, "反馈已处理，禁止重复提交");
        }
        if (!allowAllManage && !operatorUserId.equals(feedback.getSubmitterUserId())) {
            throw new BusinessException(ErrorCodes.FORBIDDEN, "仅可处理自己提交的反馈");
        }

        String action = request.getAction().trim().toUpperCase(Locale.ROOT);
        if (!"DONE".equals(action) && !"REJECT".equals(action)) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "action 仅支持 DONE/REJECT");
        }

        feedback.setProcessStatus("DONE".equals(action) ? "DONE" : "REJECTED");
        feedbackMapper.updateById(feedback);
        return feedback;
    }
}
