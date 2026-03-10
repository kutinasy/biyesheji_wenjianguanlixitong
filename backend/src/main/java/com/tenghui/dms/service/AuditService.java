package com.tenghui.dms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tenghui.dms.common.PageGuard;
import com.tenghui.dms.dto.PageData;
import com.tenghui.dms.entity.LogDownload;
import com.tenghui.dms.entity.LogLogin;
import com.tenghui.dms.entity.LogOperation;
import com.tenghui.dms.mapper.LogDownloadMapper;
import com.tenghui.dms.mapper.LogLoginMapper;
import com.tenghui.dms.mapper.LogOperationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final LogOperationMapper operationMapper;
    private final LogDownloadMapper downloadMapper;
    private final LogLoginMapper loginMapper;

    public PageData<LogOperation> operationLogs(long pageNo, long pageSize) {
        PageGuard.validate(pageNo, pageSize);
        Page<LogOperation> page = operationMapper.selectPage(
            new Page<>(pageNo, pageSize),
            new LambdaQueryWrapper<LogOperation>().orderByDesc(LogOperation::getCreatedAt)
        );
        return PageData.<LogOperation>builder()
            .total(page.getTotal())
            .pageNo(page.getCurrent())
            .pageSize(page.getSize())
            .records(page.getRecords())
            .build();
    }

    public PageData<LogDownload> downloadLogs(long pageNo, long pageSize, Long currentUserId, boolean mineOnly) {
        PageGuard.validate(pageNo, pageSize);
        LambdaQueryWrapper<LogDownload> wrapper = new LambdaQueryWrapper<>();
        if (mineOnly) {
            if (currentUserId == null) {
                wrapper.eq(LogDownload::getUserId, -1L);
            } else {
                wrapper.eq(LogDownload::getUserId, currentUserId);
            }
        }
        Page<LogDownload> page = downloadMapper.selectPage(
            new Page<>(pageNo, pageSize),
            wrapper.orderByDesc(LogDownload::getCreatedAt)
        );
        return PageData.<LogDownload>builder()
            .total(page.getTotal())
            .pageNo(page.getCurrent())
            .pageSize(page.getSize())
            .records(page.getRecords())
            .build();
    }

    public PageData<LogLogin> loginLogs(long pageNo, long pageSize) {
        PageGuard.validate(pageNo, pageSize);
        Page<LogLogin> page = loginMapper.selectPage(
            new Page<>(pageNo, pageSize),
            new LambdaQueryWrapper<LogLogin>().orderByDesc(LogLogin::getCreatedAt)
        );
        return PageData.<LogLogin>builder()
            .total(page.getTotal())
            .pageNo(page.getCurrent())
            .pageSize(page.getSize())
            .records(page.getRecords())
            .build();
    }
}
