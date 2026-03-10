package com.tenghui.dms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tenghui.dms.common.BusinessException;
import com.tenghui.dms.common.ErrorCodes;
import com.tenghui.dms.common.PageGuard;
import com.tenghui.dms.common.SecurityUtils;
import com.tenghui.dms.config.StorageProperties;
import com.tenghui.dms.dto.FileSearchRequest;
import com.tenghui.dms.dto.FileUploadMeta;
import com.tenghui.dms.dto.FileUploadResponse;
import com.tenghui.dms.dto.PageData;
import com.tenghui.dms.entity.BizProject;
import com.tenghui.dms.entity.DocApprovalTask;
import com.tenghui.dms.entity.DocFileAccess;
import com.tenghui.dms.entity.DocFile;
import com.tenghui.dms.entity.DocFileVersion;
import com.tenghui.dms.entity.DocTag;
import com.tenghui.dms.entity.LogDownload;
import com.tenghui.dms.entity.SysUser;
import com.tenghui.dms.mapper.BizProjectMapper;
import com.tenghui.dms.mapper.DocCategoryMapper;
import com.tenghui.dms.mapper.DocApprovalTaskMapper;
import com.tenghui.dms.mapper.DocFileAccessMapper;
import com.tenghui.dms.mapper.DocFileMapper;
import com.tenghui.dms.mapper.DocFileVersionMapper;
import com.tenghui.dms.mapper.DocTagMapper;
import com.tenghui.dms.mapper.LogDownloadMapper;
import com.tenghui.dms.mapper.SysUserMapper;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class FileService {

    private static final long MAX_FILE_SIZE = 200L * 1024L * 1024L;
    public static final String APPROVAL_TYPE_FILE_LOCK = "FILE_LOCK";
    public static final String APPROVAL_TYPE_FILE_UNLOCK = "FILE_UNLOCK";
    public static final String APPROVAL_TYPE_FILE_DELETE = "FILE_DELETE";
    public static final String FILE_ACCESS_GRANT_SHARE = "SHARE";

    private final DocFileMapper docFileMapper;
    private final DocFileAccessMapper docFileAccessMapper;
    private final DocApprovalTaskMapper approvalTaskMapper;
    private final DocFileVersionMapper docFileVersionMapper;
    private final DocTagMapper docTagMapper;
    private final LogDownloadMapper logDownloadMapper;
    private final BizProjectMapper projectMapper;
    private final DocCategoryMapper categoryMapper;
    private final SysUserMapper userMapper;
    private final StorageProperties storageProperties;

    @Transactional
    public FileUploadResponse upload(MultipartFile file, FileUploadMeta meta, Long userId) {
        validateFile(file);
        validateUploadMeta(meta, userId);

        String ext = getExtension(file.getOriginalFilename());
        String mimeType = file.getContentType() == null ? "application/octet-stream" : file.getContentType();

        DocFile docFile = new DocFile();
        docFile.setFileName(file.getOriginalFilename());
        docFile.setFileExt(ext);
        docFile.setMimeType(mimeType);
        docFile.setFileSize(file.getSize());
        docFile.setStoragePath("");
        docFile.setStorageName("");
        docFile.setTags(meta.getTags());
        docFile.setProjectId(meta.getProjectId());
        docFile.setCategoryId(meta.getCategoryId());
        docFile.setUploadUserId(userId);
        docFile.setFileStatus("ACTIVE");
        docFile.setLockFlag(0);
        docFile.setTopFlag(0);
        docFile.setMarkFlag(0);
        docFile.setSecretLevel(meta.getSecretLevel() == null ? "NORMAL" : meta.getSecretLevel());
        docFileMapper.insert(docFile);
        ensureTagsSaved(meta.getTags());

        String relativePath = buildRelativePath(meta.getProjectId(), meta.getCategoryId(), docFile.getId());
        String hashName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path dir = Path.of(storageProperties.getRootPath(), relativePath);
        Path target = dir.resolve(hashName);

        try {
            Files.createDirectories(dir);
            try (InputStream is = file.getInputStream()) {
                Files.copy(is, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new BusinessException(ErrorCodes.INTERNAL_ERROR, "婵烇絽娲︾换鍌炴偤閵娾晛妫橀柛銉檮椤愯棄顭块幆鎵翱閻? " + e.getMessage());
        }

        String sha256 = calculateSha256(target);

        docFile.setStoragePath(relativePath.replace("\\", "/"));
        docFile.setStorageName(hashName);
        docFile.setFileHash(sha256);
        docFileMapper.updateById(docFile);

        DocFileVersion version = new DocFileVersion();
        version.setFileId(docFile.getId());
        version.setVersionNo(1);
        version.setStoragePath(docFile.getStoragePath());
        version.setStorageName(docFile.getStorageName());
        version.setFileSize(docFile.getFileSize());
        version.setOriginalFileName(docFile.getFileName());
        version.setCreatedBy(userId);
        docFileVersionMapper.insert(version);

        return FileUploadResponse.builder()
            .fileId(docFile.getId())
            .fileName(docFile.getFileName())
            .fileStatus(docFile.getFileStatus())
            .build();
    }

    @Transactional
    public List<FileUploadResponse> batchUpload(List<MultipartFile> files, FileUploadMeta meta, Long userId) {
        List<FileUploadResponse> responses = new ArrayList<>();
        for (MultipartFile file : files) {
            responses.add(upload(file, meta, userId));
        }
        return responses;
    }

    public PageData<DocFile> search(FileSearchRequest request) {
        PageGuard.validate(request.getPageNo(), request.getPageSize());
        Page<DocFile> page = new Page<>(request.getPageNo(), request.getPageSize());
        QueryWrapper<DocFile> wrapper = new QueryWrapper<>();

        Long currentUserId = SecurityUtils.currentUserId();
        Set<Long> scopedProjectIds = resolveScopedProjectIds();
        Set<Long> grantedFileIds = resolveGrantedFileIds(currentUserId);

        if (request.getProjectId() != null) {
            wrapper.eq("project_id", request.getProjectId());
        }
        if (request.getDepartmentId() != null) {
            wrapper.inSql("project_id", "SELECT id FROM biz_project WHERE department_id = " + request.getDepartmentId());
        }
        if (request.getCategoryId() != null) {
            wrapper.eq("category_id", request.getCategoryId());
        }
        if (request.getFileName() != null && !request.getFileName().isBlank()) {
            wrapper.like("file_name", request.getFileName().trim());
        }
        if (request.getTags() != null && !request.getTags().isBlank()) {
            wrapper.like("tags", request.getTags().trim());
        }
        if (request.getFileStatus() != null && !request.getFileStatus().isBlank()) {
            wrapper.eq("file_status", request.getFileStatus().trim().toUpperCase(Locale.ROOT));
        } else {
            wrapper.ne("file_status", "DELETED");
        }
        if (request.getTopFlag() != null) {
            wrapper.eq("top_flag", request.getTopFlag() > 0 ? 1 : 0);
        }
        if (request.getMarkFlag() != null) {
            wrapper.eq("mark_flag", request.getMarkFlag() > 0 ? 1 : 0);
        }

        LocalDate startDate = request.getStartDate();
        LocalDate endDate = request.getEndDate();
        if (startDate != null) {
            wrapper.ge("created_at", startDate.atStartOfDay());
        }
        if (endDate != null) {
            wrapper.le("created_at", endDate.atTime(23, 59, 59));
        }

        applyAccessConstraint(wrapper, scopedProjectIds, grantedFileIds, currentUserId);

        String sortColumn = safeSortColumn(request.getSortBy());
        boolean asc = "asc".equalsIgnoreCase(request.getSortDir());
        wrapper.orderByDesc("top_flag");
        wrapper.orderByDesc("mark_flag");
        wrapper.orderBy(true, asc, sortColumn);

        Page<DocFile> result = docFileMapper.selectPage(page, wrapper);
        result.getRecords().forEach(this::fillPhysicalExists);
        return PageData.<DocFile>builder()
            .total(result.getTotal())
            .pageNo(result.getCurrent())
            .pageSize(result.getSize())
            .records(result.getRecords())
            .build();
    }
    public DocFile getFileById(Long fileId) {
        DocFile file = getExistingFile(fileId);
        if ("DELETED".equalsIgnoreCase(file.getFileStatus())) {
            throw new BusinessException(ErrorCodes.NOT_FOUND, "File not found");
        }
        fillPhysicalExists(file);
        return file;
    }

    @Transactional
    public void lockFile(Long fileId) {
        DocFile file = getExistingFile(fileId);
        if ("DELETED".equalsIgnoreCase(file.getFileStatus())) {
            throw new BusinessException(ErrorCodes.NOT_FOUND, "File not found");
        }
        if ("LOCKED".equalsIgnoreCase(file.getFileStatus()) && Integer.valueOf(1).equals(file.getLockFlag())) {
            return;
        }
        file.setFileStatus("LOCKED");
        file.setLockFlag(1);
        file.setUpdatedAt(LocalDateTime.now());
        docFileMapper.updateById(file);
    }

    @Transactional
    public void unlockFile(Long fileId) {
        DocFile file = getExistingFile(fileId);
        if ("DELETED".equalsIgnoreCase(file.getFileStatus())) {
            throw new BusinessException(ErrorCodes.NOT_FOUND, "File not found");
        }
        file.setFileStatus("ACTIVE");
        file.setLockFlag(0);
        file.setUpdatedAt(LocalDateTime.now());
        docFileMapper.updateById(file);
    }

    @Transactional
    public void deleteFile(Long fileId) {
        DocFile file = getExistingFile(fileId);
        if ("DELETED".equalsIgnoreCase(file.getFileStatus())) {
            return;
        }
        file.setFileStatus("DELETED");
        file.setLockFlag(1);
        file.setUpdatedAt(LocalDateTime.now());
        docFileMapper.updateById(file);
    }

    @Transactional
    public void requestLockFile(Long fileId, Long requesterId) {
        requestFileOperation(fileId, requesterId, APPROVAL_TYPE_FILE_LOCK);
    }

    @Transactional
    public void requestUnlockFile(Long fileId, Long requesterId) {
        requestFileOperation(fileId, requesterId, APPROVAL_TYPE_FILE_UNLOCK);
    }

    @Transactional
    public void requestDeleteFile(Long fileId, Long requesterId) {
        requestFileOperation(fileId, requesterId, APPROVAL_TYPE_FILE_DELETE);
    }

    @Transactional
    public void applyApprovedFileOperation(DocApprovalTask task) {
        if (task == null || task.getApprovalType() == null || task.getBizId() == null) {
            return;
        }
        String approvalType = task.getApprovalType().trim().toUpperCase(Locale.ROOT);
        switch (approvalType) {
            case APPROVAL_TYPE_FILE_LOCK -> lockFile(task.getBizId());
            case APPROVAL_TYPE_FILE_UNLOCK -> unlockFile(task.getBizId());
            case APPROVAL_TYPE_FILE_DELETE -> deleteFile(task.getBizId());
            default -> {
                return;
            }
        }
    }

    @Transactional
    public void grantShareAccess(Long fileId, Long targetUserId, Long shareRequestId, Long grantedBy) {
        if (fileId == null || targetUserId == null || shareRequestId == null) {
            return;
        }
        if (docFileMapper.selectById(fileId) == null) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "File does not exist");
        }
        if (userMapper.selectById(targetUserId) == null) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "Target user does not exist");
        }

        DocFileAccess existed = docFileAccessMapper.selectOne(
            new LambdaQueryWrapper<DocFileAccess>()
                .eq(DocFileAccess::getFileId, fileId)
                .eq(DocFileAccess::getUserId, targetUserId)
                .eq(DocFileAccess::getGrantType, FILE_ACCESS_GRANT_SHARE)
                .eq(DocFileAccess::getGrantSourceId, shareRequestId)
                .last("limit 1")
        );

        if (existed == null) {
            DocFileAccess access = new DocFileAccess();
            access.setFileId(fileId);
            access.setUserId(targetUserId);
            access.setGrantType(FILE_ACCESS_GRANT_SHARE);
            access.setGrantSourceId(shareRequestId);
            access.setGrantedBy(grantedBy);
            access.setGrantedAt(LocalDateTime.now());
            access.setRevokedFlag(0);
            docFileAccessMapper.insert(access);
            return;
        }

        if (Integer.valueOf(0).equals(existed.getRevokedFlag())) {
            return;
        }
        existed.setRevokedFlag(0);
        existed.setRevokedAt(null);
        existed.setGrantedBy(grantedBy);
        existed.setGrantedAt(LocalDateTime.now());
        docFileAccessMapper.updateById(existed);
    }

    @Transactional
    public void setTopFlag(Long fileId, boolean enabled) {
        DocFile file = getFileById(fileId);
        file.setTopFlag(enabled ? 1 : 0);
        file.setUpdatedAt(LocalDateTime.now());
        docFileMapper.updateById(file);
    }

    @Transactional
    public void setMarkFlag(Long fileId, boolean enabled) {
        DocFile file = getFileById(fileId);
        file.setMarkFlag(enabled ? 1 : 0);
        file.setUpdatedAt(LocalDateTime.now());
        docFileMapper.updateById(file);
    }

    public List<DocFileVersion> listVersions(Long fileId) {
        getFileById(fileId);
        return docFileVersionMapper.selectList(
            new LambdaQueryWrapper<DocFileVersion>()
                .eq(DocFileVersion::getFileId, fileId)
                .orderByDesc(DocFileVersion::getVersionNo)
        );
    }

    public List<String> listTags() {
        Set<String> allTags = new TreeSet<>();
        for (String tag : docTagMapper.listTagNames()) {
            addNormalizedTag(allTags, tag);
        }
        for (String rawTags : docFileMapper.listRawTags()) {
            if (rawTags == null || rawTags.isBlank()) {
                continue;
            }
            String[] pieces = rawTags.split("[,\\uFF0C]");
            for (String piece : pieces) {
                addNormalizedTag(allTags, piece);
            }
        }
        return new ArrayList<>(allTags);
    }

    public DocFileVersion getVersion(Long fileId, Integer versionNo) {
        DocFileVersion version = docFileVersionMapper.selectOne(
            new LambdaQueryWrapper<DocFileVersion>()
                .eq(DocFileVersion::getFileId, fileId)
                .eq(DocFileVersion::getVersionNo, versionNo)
                .last("limit 1")
        );
        if (version == null) {
            throw new BusinessException(ErrorCodes.NOT_FOUND, "Version not found");
        }
        return version;
    }

    @Transactional
    public FileUploadResponse updateVersion(Long fileId, MultipartFile file, Long userId) {
        DocFile existing = getFileById(fileId);
        validateFile(file);
        if ("LOCKED".equalsIgnoreCase(existing.getFileStatus())) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "Locked files cannot update version");
        }

        String ext = getExtension(file.getOriginalFilename());
        String mimeType = file.getContentType() == null ? "application/octet-stream" : file.getContentType();

        int currentMaxVersion = docFileVersionMapper.selectList(
            new LambdaQueryWrapper<DocFileVersion>().eq(DocFileVersion::getFileId, fileId)
        ).stream().map(DocFileVersion::getVersionNo).max(Integer::compareTo).orElse(0);

        String relativePath = buildRelativePath(existing.getProjectId(), existing.getCategoryId(), existing.getId());
        String hashName = "v" + (currentMaxVersion + 1) + "_" + UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path dir = Path.of(storageProperties.getRootPath(), relativePath);
        Path target = dir.resolve(hashName);

        try {
            Files.createDirectories(dir);
            try (InputStream is = file.getInputStream()) {
                Files.copy(is, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new BusinessException(ErrorCodes.INTERNAL_ERROR, "婵烇絽娲︾换鍌炴偤閵娾晛妫橀柟娈垮枛椤ｅジ鏌￠崼顐㈠闁靛洦鍨归幏? " + e.getMessage());
        }

        String sha256 = calculateSha256(target);

        existing.setFileName(file.getOriginalFilename());
        existing.setFileExt(ext);
        existing.setMimeType(mimeType);
        existing.setFileSize(file.getSize());
        existing.setStoragePath(relativePath.replace("\\", "/"));
        existing.setStorageName(hashName);
        existing.setFileHash(sha256);
        existing.setUpdatedAt(LocalDateTime.now());
        docFileMapper.updateById(existing);

        DocFileVersion version = new DocFileVersion();
        version.setFileId(existing.getId());
        version.setVersionNo(currentMaxVersion + 1);
        version.setStoragePath(existing.getStoragePath());
        version.setStorageName(existing.getStorageName());
        version.setFileSize(existing.getFileSize());
        version.setOriginalFileName(existing.getFileName());
        version.setCreatedBy(userId);
        docFileVersionMapper.insert(version);

        return FileUploadResponse.builder()
            .fileId(existing.getId())
            .fileName(existing.getFileName())
            .fileStatus(existing.getFileStatus())
            .build();
    }

    public Path resolveFilePath(DocFile docFile) {
        Path path = resolvePath(docFile.getStoragePath(), docFile.getStorageName());
        if (!Files.exists(path) || !Files.isReadable(path)) {
            throw new BusinessException(ErrorCodes.NOT_FOUND, "文件实体不存在或不可读，请上传真实文件后再预览/下载");
        }
        return path;
    }

    public Path resolveVersionPath(DocFileVersion version) {
        Path path = resolvePath(version.getStoragePath(), version.getStorageName());
        if (!Files.exists(path) || !Files.isReadable(path)) {
            throw new BusinessException(ErrorCodes.NOT_FOUND, "历史版本实体不存在或不可读");
        }
        return path;
    }

    public void recordDownload(DocFile file, Long userId, String username, HttpServletRequest request) {
        LogDownload logDownload = new LogDownload();
        logDownload.setFileId(file.getId());
        logDownload.setUserId(userId);
        logDownload.setUsername(username);
        logDownload.setRequestIp(request.getRemoteAddr());
        logDownload.setUserAgent(request.getHeader("User-Agent"));
        logDownloadMapper.insert(logDownload);
    }

    private String safeSortColumn(String sortBy) {
        if (sortBy == null || sortBy.isBlank()) {
            return "created_at";
        }
        return switch (sortBy) {
            case "file_name", "file_size", "created_at", "updated_at" -> sortBy;
            default -> "created_at";
        };
    }

    private String buildRelativePath(Long projectId, Long categoryId, Long fileId) {
        LocalDate now = LocalDate.now();
        return String.format("%d/%02d/%d/%d/%d", now.getYear(), now.getMonthValue(), projectId, categoryId, fileId);
    }

    private Path resolvePath(String rawStoragePath, String rawStorageName) {
        String storagePath = sanitizeRelativePath(rawStoragePath);
        String storageName = sanitizeRelativePath(rawStorageName);

        Path root = Path.of(storageProperties.getRootPath()).normalize();
        Path relative = storagePath.isBlank() ? Path.of(storageName) : Path.of(storagePath, storageName);
        Path resolved = root.resolve(relative).normalize();
        if (!resolved.startsWith(root)) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "Illegal file path");
        }
        return resolved;
    }

    private String sanitizeRelativePath(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String normalized = raw.replace("\\", "/").trim();
        while (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        return normalized;
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "Uploaded file is empty");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "Uploaded file exceeds 200MB limit");
        }
        String ext = getExtension(file.getOriginalFilename());
        if (ext.isBlank() || storageProperties.getAllowedExtensions() == null || storageProperties.getAllowedExtensions().stream()
            .noneMatch(s -> s.equalsIgnoreCase(ext))) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "闂佸搫鍊稿ú锝呪枎閵忋倕鍐€闁绘挸娴风涵鈧繛鎴炴尭缁夋潙锕㈤鍫熷剬闁芥ê顦伴崐鎶芥煕濡や焦纾婚柤? " + ext);
        }
    }

    private void validateUploadMeta(FileUploadMeta meta, Long userId) {
        if (meta == null || meta.getProjectId() == null || meta.getCategoryId() == null) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "projectId/categoryId is required");
        }
        BizProject project = projectMapper.selectById(meta.getProjectId());
        if (project == null) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "Project does not exist");
        }
        assertProjectAccessible(project.getId());
        if (categoryMapper.selectById(meta.getCategoryId()) == null) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "Category does not exist");
        }
        if (userId == null || userMapper.selectById(userId) == null) {
            throw new BusinessException(ErrorCodes.UNAUTHORIZED, "Current user does not exist or is not logged in");
        }
    }

    private PageData<DocFile> emptyPage(FileSearchRequest request) {
        return PageData.<DocFile>builder()
            .total(0L)
            .pageNo(request.getPageNo())
            .pageSize(request.getPageSize())
            .records(List.of())
            .build();
    }

    private Set<Long> resolveGrantedFileIds(Long userId) {
        if (userId == null) {
            return Set.of();
        }
        return docFileAccessMapper.selectList(
                new LambdaQueryWrapper<DocFileAccess>()
                    .select(DocFileAccess::getFileId)
                    .eq(DocFileAccess::getUserId, userId)
                    .eq(DocFileAccess::getRevokedFlag, 0)
            ).stream()
            .map(DocFileAccess::getFileId)
            .filter(id -> id != null && id > 0)
            .collect(Collectors.toCollection(HashSet::new));
    }

    private void applyAccessConstraint(QueryWrapper<DocFile> wrapper,
                                       Set<Long> scopedProjectIds,
                                       Set<Long> grantedFileIds,
                                       Long currentUserId) {
        if (isSystemAdmin()) {
            return;
        }

        if (scopedProjectIds != null) {
            boolean hasProjectScope = !scopedProjectIds.isEmpty();
            boolean hasExplicitFileScope = grantedFileIds != null && !grantedFileIds.isEmpty();
            if (!hasProjectScope && !hasExplicitFileScope) {
                wrapper.eq("id", -1L);
                return;
            }
            wrapper.and(w -> {
                if (hasProjectScope) {
                    w.in("project_id", scopedProjectIds);
                }
                if (hasExplicitFileScope) {
                    if (hasProjectScope) {
                        w.or();
                    }
                    w.in("id", grantedFileIds);
                }
            });
        }

        if (SecurityUtils.hasAuthority("ROLE_PROJECT_LIAISON")) {
            boolean hasExplicitFileScope = grantedFileIds != null && !grantedFileIds.isEmpty();
            Long userId = currentUserId == null ? -1L : currentUserId;
            wrapper.and(w -> {
                w.ne("secret_level", "SECRET")
                    .or()
                    .eq("upload_user_id", userId);
                if (hasExplicitFileScope) {
                    w.or().in("id", grantedFileIds);
                }
            });
        }
    }

    private Set<Long> resolveScopedProjectIds() {
        if (isSystemAdmin()) {
            return null;
        }
        Long userId = SecurityUtils.currentUserId();
        if (userId == null) {
            return Set.of();
        }
        if (SecurityUtils.hasAuthority("ROLE_PROJECT_LEADER")) {
            return listProjectIdsByLeader(userId);
        }
        if (SecurityUtils.hasAuthority("ROLE_DEPT_LEADER") || SecurityUtils.hasAuthority("ROLE_PROJECT_LIAISON")) {
            SysUser user = userMapper.selectById(userId);
            if (user == null || user.getDepartmentId() == null) {
                return Set.of();
            }
            return listProjectIdsByDepartment(user.getDepartmentId());
        }
        return null;
    }

    private Set<Long> listProjectIdsByDepartment(Long departmentId) {
        if (departmentId == null) {
            return Set.of();
        }
        return projectMapper.selectList(
                new LambdaQueryWrapper<BizProject>()
                    .select(BizProject::getId)
                    .eq(BizProject::getDepartmentId, departmentId)
                    .eq(BizProject::getProjectStatus, "ACTIVE")
            ).stream()
            .map(BizProject::getId)
            .collect(Collectors.toCollection(HashSet::new));
    }

    private Set<Long> listProjectIdsByLeader(Long leaderUserId) {
        if (leaderUserId == null) {
            return Set.of();
        }
        return projectMapper.selectList(
                new LambdaQueryWrapper<BizProject>()
                    .select(BizProject::getId)
                    .eq(BizProject::getProjectLeaderUserId, leaderUserId)
                    .eq(BizProject::getProjectStatus, "ACTIVE")
            ).stream()
            .map(BizProject::getId)
            .collect(Collectors.toCollection(HashSet::new));
    }

    private void assertProjectAccessible(Long projectId) {
        Set<Long> scopedProjectIds = resolveScopedProjectIds();
        if (scopedProjectIds == null) {
            return;
        }
        if (projectId == null || !scopedProjectIds.contains(projectId)) {
            throw new BusinessException(ErrorCodes.FORBIDDEN, "仅可访问授权范围内的项目资料");
        }
    }

    private boolean hasActiveFileGrant(Long fileId, Long userId) {
        if (fileId == null || userId == null) {
            return false;
        }
        return docFileAccessMapper.selectCount(
            new LambdaQueryWrapper<DocFileAccess>()
                .eq(DocFileAccess::getFileId, fileId)
                .eq(DocFileAccess::getUserId, userId)
                .eq(DocFileAccess::getRevokedFlag, 0)
        ) > 0;
    }

    private void assertFileAccessible(DocFile file) {
        if (isSystemAdmin()) {
            return;
        }
        Long userId = SecurityUtils.currentUserId();
        if (userId == null) {
            throw new BusinessException(ErrorCodes.FORBIDDEN, "No permission to access this file");
        }
        if (hasActiveFileGrant(file.getId(), userId)) {
            return;
        }

        assertProjectAccessible(file.getProjectId());

        if (SecurityUtils.hasAuthority("ROLE_PROJECT_LIAISON")
            && "SECRET".equalsIgnoreCase(file.getSecretLevel())
            && !userId.equals(file.getUploadUserId())) {
            throw new BusinessException(ErrorCodes.FORBIDDEN, "Secret file requires explicit authorization");
        }
    }

    private boolean isSystemAdmin() {
        return SecurityUtils.hasAuthority("ROLE_SYS_ADMIN") || SecurityUtils.hasAuthority("admin:user:manage");
    }

    private void fillPhysicalExists(DocFile file) {
        file.setPhysicalExists(isPhysicalReadable(file) ? 1 : 0);
    }

    private boolean isPhysicalReadable(DocFile file) {
        if (file == null) {
            return false;
        }
        try {
            Path path = resolvePath(file.getStoragePath(), file.getStorageName());
            return Files.exists(path) && Files.isReadable(path) && Files.isRegularFile(path);
        } catch (Exception ignored) {
            return false;
        }
    }

    private DocFile getExistingFile(Long fileId) {
        DocFile file = docFileMapper.selectById(fileId);
        if (file == null) {
            throw new BusinessException(ErrorCodes.NOT_FOUND, "File not found");
        }
        assertFileAccessible(file);
        return file;
    }

    private void requestFileOperation(Long fileId, Long requesterId, String approvalType) {
        if (requesterId == null) {
            throw new BusinessException(ErrorCodes.UNAUTHORIZED, "Current user not found");
        }
        DocFile file = getExistingFile(fileId);
        String status = file.getFileStatus() == null ? "" : file.getFileStatus().trim().toUpperCase(Locale.ROOT);
        switch (approvalType) {
            case APPROVAL_TYPE_FILE_LOCK -> {
                if ("DELETED".equals(status)) {
                    throw new BusinessException(ErrorCodes.BAD_REQUEST, "Deleted file cannot be locked");
                }
                if ("LOCKED".equals(status) || Integer.valueOf(1).equals(file.getLockFlag())) {
                    throw new BusinessException(ErrorCodes.CONFLICT, "File is already locked");
                }
            }
            case APPROVAL_TYPE_FILE_UNLOCK -> {
                if ("DELETED".equals(status)) {
                    throw new BusinessException(ErrorCodes.BAD_REQUEST, "Deleted file cannot be unlocked");
                }
                if (!"LOCKED".equals(status) && !Integer.valueOf(1).equals(file.getLockFlag())) {
                    throw new BusinessException(ErrorCodes.CONFLICT, "Only locked files can request unlock");
                }
            }
            case APPROVAL_TYPE_FILE_DELETE -> {
                if ("DELETED".equals(status)) {
                    throw new BusinessException(ErrorCodes.CONFLICT, "File is already deleted");
                }
            }
            default -> throw new BusinessException(ErrorCodes.BAD_REQUEST, "Unsupported file operation request");
        }

        long pendingCount = approvalTaskMapper.selectCount(
            new LambdaQueryWrapper<DocApprovalTask>()
                .eq(DocApprovalTask::getApprovalType, approvalType)
                .eq(DocApprovalTask::getBizId, file.getId())
                .eq(DocApprovalTask::getApprovalStatus, "PENDING")
        );
        if (pendingCount > 0) {
            throw new BusinessException(ErrorCodes.CONFLICT, "A pending request already exists for this file");
        }

        BizProject project = projectMapper.selectById(file.getProjectId());
        if (project == null || project.getProjectLeaderUserId() == null) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "Project leader is not configured");
        }

        SysUser assignee = userMapper.selectById(project.getProjectLeaderUserId());
        if (assignee == null || !"ENABLED".equalsIgnoreCase(assignee.getAccountStatus())) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "Assigned approver is unavailable");
        }
        if (userMapper.selectById(requesterId) == null) {
            throw new BusinessException(ErrorCodes.UNAUTHORIZED, "Current user not found");
        }

        DocApprovalTask task = new DocApprovalTask();
        task.setApprovalType(approvalType);
        task.setBizId(file.getId());
        task.setTitle(buildApprovalTitle(file.getFileName(), approvalType));
        task.setAssigneeUserId(project.getProjectLeaderUserId());
        task.setRequesterUserId(requesterId);
        task.setApprovalStatus("PENDING");
        approvalTaskMapper.insert(task);
    }

    private String buildApprovalTitle(String fileName, String approvalType) {
        String opText = switch (approvalType) {
            case APPROVAL_TYPE_FILE_LOCK -> "锁定";
            case APPROVAL_TYPE_FILE_UNLOCK -> "解锁";
            case APPROVAL_TYPE_FILE_DELETE -> "删除";
            default -> "操作";
        };
        String name = (fileName == null || fileName.isBlank()) ? "未命名文件" : fileName;
        return "文件" + opText + "申请：" + name;
    }

    private String getExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    private String calculateSha256(Path path) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = Files.readAllBytes(path);
            byte[] hash = digest.digest(bytes);
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException | IOException e) {
            throw new BusinessException(ErrorCodes.INTERNAL_ERROR, "闂佹眹鍨婚崰鎰板垂濮樿泛妫橀柛銉檮椤愪粙鏌熼懞銉劸妞も晪闄勫鍕綇椤愩儛? " + e.getMessage());
        }
    }

    private void ensureTagsSaved(String rawTags) {
        if (rawTags == null || rawTags.isBlank()) {
            return;
        }
        String[] pieces = rawTags.split("[,\\uFF0C]");
        for (String piece : pieces) {
            String tagName = piece == null ? "" : piece.trim();
            if (tagName.isEmpty()) {
                continue;
            }
            DocTag existed = docTagMapper.selectOne(
                new LambdaQueryWrapper<DocTag>().eq(DocTag::getTagName, tagName).last("limit 1")
            );
            if (existed == null) {
                DocTag tag = new DocTag();
                tag.setTagName(tagName);
                docTagMapper.insert(tag);
            }
        }
    }

    private void addNormalizedTag(Set<String> target, String rawTag) {
        if (rawTag == null) {
            return;
        }
        String normalized = rawTag.trim();
        if (!normalized.isEmpty()) {
            target.add(normalized);
        }
    }
}

