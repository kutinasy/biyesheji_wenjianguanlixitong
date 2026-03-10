package com.tenghui.dms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tenghui.dms.common.BusinessException;
import com.tenghui.dms.common.ErrorCodes;
import com.tenghui.dms.common.PageGuard;
import com.tenghui.dms.dto.PageData;
import com.tenghui.dms.dto.ReviewRequest;
import com.tenghui.dms.dto.ShareApplyRequest;
import com.tenghui.dms.dto.UserOption;
import com.tenghui.dms.entity.DocShareRequest;
import com.tenghui.dms.mapper.DocFileMapper;
import com.tenghui.dms.mapper.DocShareRequestMapper;
import com.tenghui.dms.mapper.SysUserMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ShareService {

    private final DocShareRequestMapper shareRequestMapper;
    private final DocFileMapper fileMapper;
    private final SysUserMapper userMapper;
    private final FileService fileService;

    @Transactional
    public DocShareRequest apply(ShareApplyRequest request, Long applicantId) {
        if (request.getFileId() == null || fileMapper.selectById(request.getFileId()) == null) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "资料不存在");
        }
        if (request.getReviewerUserId() == null || userMapper.selectById(request.getReviewerUserId()) == null) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "审批人不存在");
        }
        if (applicantId == null || userMapper.selectById(applicantId) == null) {
            throw new BusinessException(ErrorCodes.UNAUTHORIZED, "申请人不存在或未登录");
        }

        DocShareRequest shareRequest = new DocShareRequest();
        shareRequest.setFileId(request.getFileId());
        shareRequest.setApplicantUserId(applicantId);
        shareRequest.setReviewerUserId(request.getReviewerUserId());
        shareRequest.setReason(request.getReason());
        shareRequest.setShareStatus("PENDING");
        shareRequestMapper.insert(shareRequest);
        return shareRequest;
    }

    public PageData<DocShareRequest> list(long pageNo, long pageSize, Long currentUserId, String status) {
        PageGuard.validate(pageNo, pageSize);
        LambdaQueryWrapper<DocShareRequest> wrapper = new LambdaQueryWrapper<>();

        if (currentUserId != null) {
            wrapper.and(w -> w
                .eq(DocShareRequest::getReviewerUserId, currentUserId)
                .or()
                .eq(DocShareRequest::getApplicantUserId, currentUserId));
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(DocShareRequest::getShareStatus, status.trim().toUpperCase(Locale.ROOT));
        }

        wrapper.orderByDesc(DocShareRequest::getCreatedAt);
        Page<DocShareRequest> page = shareRequestMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        return PageData.<DocShareRequest>builder()
            .total(page.getTotal())
            .pageNo(page.getCurrent())
            .pageSize(page.getSize())
            .records(page.getRecords())
            .build();
    }

    @Transactional
    public DocShareRequest review(ReviewRequest request, Long reviewerId, boolean allowAllManage) {
        if (request == null || request.getId() == null) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "共享审批参数不完整");
        }

        DocShareRequest shareRequest = shareRequestMapper.selectById(request.getId());
        if (shareRequest == null) {
            throw new BusinessException(ErrorCodes.NOT_FOUND, "共享申请不存在");
        }
        if (!"PENDING".equals(shareRequest.getShareStatus())) {
            throw new BusinessException(ErrorCodes.CONFLICT, "共享申请已处理，禁止重复提交");
        }
        if (!allowAllManage && !shareRequest.getReviewerUserId().equals(reviewerId)) {
            throw new BusinessException(ErrorCodes.FORBIDDEN, "仅可处理分配给自己的共享申请");
        }

        if (request.getAction() == null || request.getAction().isBlank()) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "action 不能为空，且仅支持 APPROVE/REJECT");
        }
        String action = request.getAction().trim().toUpperCase(Locale.ROOT);
        if (!"APPROVE".equals(action) && !"REJECT".equals(action)) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "action 仅支持 APPROVE/REJECT");
        }

        shareRequest.setShareStatus("APPROVE".equals(action) ? "APPROVED" : "REJECTED");
        shareRequest.setReviewedComment(request.getComment());
        shareRequest.setReviewedAt(LocalDateTime.now());
        shareRequestMapper.updateById(shareRequest);
        if ("APPROVE".equals(action)) {
            fileService.grantShareAccess(shareRequest.getFileId(), shareRequest.getApplicantUserId(), shareRequest.getId(), reviewerId);
        }
        return shareRequest;
    }

    public List<UserOption> reviewers() {
        return userMapper.findShareReviewers();
    }
}
