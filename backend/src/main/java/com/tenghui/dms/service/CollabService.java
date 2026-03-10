package com.tenghui.dms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tenghui.dms.common.BusinessException;
import com.tenghui.dms.common.ErrorCodes;
import com.tenghui.dms.common.PageGuard;
import com.tenghui.dms.dto.CollabCreateRequest;
import com.tenghui.dms.dto.PageData;
import com.tenghui.dms.dto.ReviewRequest;
import com.tenghui.dms.entity.DocCollabRequest;
import com.tenghui.dms.mapper.BizProjectMapper;
import com.tenghui.dms.mapper.DocCollabRequestMapper;
import com.tenghui.dms.mapper.SysUserMapper;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CollabService {

    private final DocCollabRequestMapper collabRequestMapper;
    private final BizProjectMapper projectMapper;
    private final SysUserMapper userMapper;

    public DocCollabRequest create(CollabCreateRequest request, Long userId) {
        if (request.getProjectId() == null || projectMapper.selectById(request.getProjectId()) == null) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "项目不存在");
        }
        if (request.getTargetUserId() == null || userMapper.selectById(request.getTargetUserId()) == null) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "目标用户不存在");
        }
        if (userId == null || userMapper.selectById(userId) == null) {
            throw new BusinessException(ErrorCodes.UNAUTHORIZED, "当前用户不存在或未登录");
        }

        DocCollabRequest entity = new DocCollabRequest();
        entity.setProjectId(request.getProjectId());
        entity.setRequesterUserId(userId);
        entity.setTargetUserId(request.getTargetUserId());
        entity.setRequestType(request.getRequestType());
        entity.setContent(request.getContent());
        entity.setProcessStatus("PENDING");
        collabRequestMapper.insert(entity);
        return entity;
    }

    public PageData<DocCollabRequest> list(long pageNo, long pageSize, Long userId, String status) {
        PageGuard.validate(pageNo, pageSize);
        LambdaQueryWrapper<DocCollabRequest> wrapper = new LambdaQueryWrapper<>();
        if (userId != null) {
            wrapper.and(w -> w.eq(DocCollabRequest::getRequesterUserId, userId).or().eq(DocCollabRequest::getTargetUserId, userId));
        }
        wrapper.orderByDesc(DocCollabRequest::getCreatedAt);
        if (status != null && !status.isBlank()) {
            wrapper.eq(DocCollabRequest::getProcessStatus, status.trim().toUpperCase(Locale.ROOT));
        }
        Page<DocCollabRequest> page = collabRequestMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        return PageData.<DocCollabRequest>builder()
            .total(page.getTotal())
            .pageNo(page.getCurrent())
            .pageSize(page.getSize())
            .records(page.getRecords())
            .build();
    }

    @Transactional
    public DocCollabRequest process(ReviewRequest request, Long operatorUserId, boolean allowAllManage) {
        if (operatorUserId == null || userMapper.selectById(operatorUserId) == null) {
            throw new BusinessException(ErrorCodes.UNAUTHORIZED, "当前用户不存在或未登录");
        }
        if (request == null || request.getId() == null) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "协同处理参数不完整");
        }
        if (request.getAction() == null || request.getAction().isBlank()) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "action 不能为空，且仅支持 DONE/REJECT");
        }

        DocCollabRequest entity = collabRequestMapper.selectById(request.getId());
        if (entity == null) {
            throw new BusinessException(ErrorCodes.NOT_FOUND, "协同请求不存在");
        }
        if (!"PENDING".equalsIgnoreCase(entity.getProcessStatus())) {
            throw new BusinessException(ErrorCodes.CONFLICT, "协同请求已处理，禁止重复提交");
        }
        if (!allowAllManage) {
            boolean related = operatorUserId.equals(entity.getRequesterUserId()) || operatorUserId.equals(entity.getTargetUserId());
            if (!related) {
                throw new BusinessException(ErrorCodes.FORBIDDEN, "仅可处理与自己相关的协同请求");
            }
        }

        String action = request.getAction().trim().toUpperCase(Locale.ROOT);
        if (!"DONE".equals(action) && !"REJECT".equals(action)) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "action 仅支持 DONE/REJECT");
        }

        entity.setProcessStatus("DONE".equals(action) ? "DONE" : "REJECTED");
        collabRequestMapper.updateById(entity);
        return entity;
    }
}
