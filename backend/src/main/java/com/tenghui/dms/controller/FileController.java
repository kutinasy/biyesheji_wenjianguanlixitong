package com.tenghui.dms.controller;

import com.tenghui.dms.common.ApiResponse;
import com.tenghui.dms.common.SecurityUtils;
import com.tenghui.dms.common.TraceIdContext;
import com.tenghui.dms.dto.FileSearchRequest;
import com.tenghui.dms.dto.FileUploadMeta;
import com.tenghui.dms.dto.FileUploadResponse;
import com.tenghui.dms.dto.PageData;
import com.tenghui.dms.entity.DocFile;
import com.tenghui.dms.entity.DocFileVersion;
import com.tenghui.dms.service.FileService;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRange;
import org.springframework.http.HttpStatus;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @PostMapping("/upload")
    @PreAuthorize("hasAuthority('file:upload')")
    public ApiResponse<FileUploadResponse> upload(@RequestParam("file") MultipartFile file,
                                                  @RequestParam("projectId") Long projectId,
                                                  @RequestParam("categoryId") Long categoryId,
                                                  @RequestParam(value = "tags", required = false) String tags,
                                                  @RequestParam(value = "secretLevel", required = false) String secretLevel) {
        FileUploadMeta meta = new FileUploadMeta();
        meta.setProjectId(projectId);
        meta.setCategoryId(categoryId);
        meta.setTags(tags);
        meta.setSecretLevel(secretLevel == null ? "NORMAL" : secretLevel);
        return ApiResponse.success(fileService.upload(file, meta, SecurityUtils.currentUserId()), TraceIdContext.get());
    }

    @PostMapping("/batch-upload")
    @PreAuthorize("hasAuthority('file:batch_upload')")
    public ApiResponse<List<FileUploadResponse>> batchUpload(@RequestParam("files") List<MultipartFile> files,
                                                             @RequestParam("projectId") Long projectId,
                                                             @RequestParam("categoryId") Long categoryId,
                                                             @RequestParam(value = "tags", required = false) String tags,
                                                             @RequestParam(value = "secretLevel", required = false) String secretLevel) {
        FileUploadMeta meta = new FileUploadMeta();
        meta.setProjectId(projectId);
        meta.setCategoryId(categoryId);
        meta.setTags(tags);
        meta.setSecretLevel(secretLevel == null ? "NORMAL" : secretLevel);
        return ApiResponse.success(fileService.batchUpload(files, meta, SecurityUtils.currentUserId()), TraceIdContext.get());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('file:search')")
    public ApiResponse<DocFile> detail(@PathVariable("id") Long id) {
        return ApiResponse.success(fileService.getFileById(id), TraceIdContext.get());
    }

    @GetMapping("/{id}/versions")
    @PreAuthorize("hasAuthority('file:version:view')")
    public ApiResponse<List<DocFileVersion>> versions(@PathVariable("id") Long id) {
        return ApiResponse.success(fileService.listVersions(id), TraceIdContext.get());
    }

    @PostMapping("/{id}/versions")
    @PreAuthorize("hasAuthority('file:version:update')")
    public ApiResponse<FileUploadResponse> updateVersion(@PathVariable("id") Long id,
                                                         @RequestParam("file") MultipartFile file) {
        return ApiResponse.success(fileService.updateVersion(id, file, SecurityUtils.currentUserId()), TraceIdContext.get());
    }

    @PostMapping("/{id}/lock")
    @PreAuthorize("hasAuthority('file:lock')")
    public ApiResponse<Void> lock(@PathVariable("id") Long id) {
        fileService.lockFile(id);
        return ApiResponse.success(null, TraceIdContext.get());
    }

    @PostMapping("/{id}/unlock")
    @PreAuthorize("hasAuthority('file:lock')")
    public ApiResponse<Void> unlock(@PathVariable("id") Long id) {
        fileService.unlockFile(id);
        return ApiResponse.success(null, TraceIdContext.get());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('file:lock')")
    public ApiResponse<Void> delete(@PathVariable("id") Long id) {
        fileService.deleteFile(id);
        return ApiResponse.success(null, TraceIdContext.get());
    }

    @PostMapping("/{id}/lock-request")
    @PreAuthorize("hasAuthority('file:upload') or hasAuthority('file:version:update') or hasAuthority('approval:view') or hasAuthority('admin:user:manage')")
    public ApiResponse<Void> requestLock(@PathVariable("id") Long id) {
        fileService.requestLockFile(id, SecurityUtils.currentUserId());
        return ApiResponse.success(null, TraceIdContext.get());
    }

    @PostMapping("/{id}/unlock-request")
    @PreAuthorize("hasAuthority('file:upload') or hasAuthority('file:version:update') or hasAuthority('approval:view') or hasAuthority('admin:user:manage')")
    public ApiResponse<Void> requestUnlock(@PathVariable("id") Long id) {
        fileService.requestUnlockFile(id, SecurityUtils.currentUserId());
        return ApiResponse.success(null, TraceIdContext.get());
    }

    @PostMapping("/{id}/delete-request")
    @PreAuthorize("hasAuthority('file:upload') or hasAuthority('file:version:update') or hasAuthority('approval:view') or hasAuthority('admin:user:manage')")
    public ApiResponse<Void> requestDelete(@PathVariable("id") Long id) {
        fileService.requestDeleteFile(id, SecurityUtils.currentUserId());
        return ApiResponse.success(null, TraceIdContext.get());
    }

    @PostMapping("/{id}/top")
    @PreAuthorize("hasAuthority('file:mark')")
    public ApiResponse<Void> top(@PathVariable("id") Long id,
                                 @RequestParam(defaultValue = "true") boolean enabled) {
        fileService.setTopFlag(id, enabled);
        return ApiResponse.success(null, TraceIdContext.get());
    }

    @PostMapping("/{id}/mark")
    @PreAuthorize("hasAuthority('file:mark')")
    public ApiResponse<Void> mark(@PathVariable("id") Long id,
                                  @RequestParam(defaultValue = "true") boolean enabled) {
        fileService.setMarkFlag(id, enabled);
        return ApiResponse.success(null, TraceIdContext.get());
    }

    @GetMapping("/search")
    @PreAuthorize("hasAuthority('file:search')")
    public ApiResponse<PageData<DocFile>> search(@ModelAttribute FileSearchRequest request) {
        return ApiResponse.success(fileService.search(request), TraceIdContext.get());
    }

    @GetMapping("/tags")
    @PreAuthorize("hasAuthority('file:search')")
    public ApiResponse<List<String>> tags() {
        return ApiResponse.success(fileService.listTags(), TraceIdContext.get());
    }

    @GetMapping("/{id}/preview")
    @PreAuthorize("hasAuthority('file:preview')")
    public ResponseEntity<?> preview(@PathVariable("id") Long id, HttpServletRequest request) throws IOException {
        DocFile file = fileService.getFileById(id);
        Path path = fileService.resolveFilePath(file);
        UrlResource resource = new UrlResource(path.toUri());
        String mimeType = file.getMimeType() == null ? MediaType.APPLICATION_OCTET_STREAM_VALUE : file.getMimeType();
        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(mimeType);
        } catch (InvalidMediaTypeException ignored) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }
        long fileSize = Files.size(path);

        String rangeHeader = request.getHeader(HttpHeaders.RANGE);
        if (rangeHeader != null && !rangeHeader.isBlank() && mimeType.toLowerCase().contains("pdf")) {
            try {
                List<HttpRange> ranges = HttpRange.parseRanges(rangeHeader);
                if (!ranges.isEmpty()) {
                    HttpRange range = ranges.getFirst();
                    long start = range.getRangeStart(fileSize);
                    long end = range.getRangeEnd(fileSize);
                    if (start >= fileSize || end < start) {
                        return ResponseEntity.status(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE)
                            .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                            .header(HttpHeaders.CONTENT_RANGE, "bytes */" + fileSize)
                            .build();
                    }
                    long chunkSize = end - start + 1;
                    Resource regionResource = rangedResource(path, start, chunkSize);
                    return ResponseEntity.status(HttpStatus.PARTIAL_CONTENT)
                        .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                        .header(HttpHeaders.CONTENT_DISPOSITION, inlineDisposition(file.getFileName()))
                        .header(HttpHeaders.CONTENT_RANGE, "bytes " + start + "-" + end + "/" + fileSize)
                        .contentType(mediaType)
                        .contentLength(chunkSize)
                        .body(regionResource);
                }
            } catch (IllegalArgumentException ignored) {
                return ResponseEntity.status(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE)
                    .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                    .header(HttpHeaders.CONTENT_RANGE, "bytes */" + fileSize)
                    .build();
            }
        }

        return ResponseEntity.ok()
            .header(HttpHeaders.ACCEPT_RANGES, "bytes")
            .header(HttpHeaders.CONTENT_DISPOSITION, inlineDisposition(file.getFileName()))
            .contentType(mediaType)
            .contentLength(fileSize)
            .body(resource);
    }

    @GetMapping("/{id}/download")
    @PreAuthorize("hasAuthority('file:download')")
    public ResponseEntity<Resource> download(@PathVariable("id") Long id, HttpServletRequest request) throws IOException {
        DocFile file = fileService.getFileById(id);
        Path path = fileService.resolveFilePath(file);
        fileService.recordDownload(file, SecurityUtils.currentUserId(), SecurityUtils.currentUsername(), request);

        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, attachmentDisposition(file.getFileName()))
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .contentLength(Files.size(path))
            .body(new FileSystemResource(path));
    }

    @GetMapping("/{id}/versions/{versionNo}/download")
    @PreAuthorize("hasAuthority('file:version:view')")
    public ResponseEntity<Resource> downloadVersion(@PathVariable("id") Long id,
                                                    @PathVariable("versionNo") Integer versionNo,
                                                    HttpServletRequest request) throws IOException {
        DocFile file = fileService.getFileById(id);
        DocFileVersion version = fileService.getVersion(id, versionNo);
        Path path = fileService.resolveVersionPath(version);
        fileService.recordDownload(file, SecurityUtils.currentUserId(), SecurityUtils.currentUsername(), request);

        String downloadName = version.getOriginalFileName();
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, attachmentDisposition(downloadName))
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .contentLength(Files.size(path))
            .body(new FileSystemResource(path));
    }

    private String inlineDisposition(String fileName) {
        return "inline; filename=\"" + safeFileName(fileName) + "\"";
    }

    private String attachmentDisposition(String fileName) {
        return "attachment; filename=\"" + safeFileName(fileName) + "\"";
    }

    private String safeFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "file";
        }
        return fileName.replace("\"", "_");
    }

    private Resource rangedResource(Path path, long start, long length) throws IOException {
        RandomAccessFile raf = new RandomAccessFile(path.toFile(), "r");
        raf.seek(start);
        InputStream limitedStream = new InputStream() {
            private long remaining = length;

            @Override
            public int read() throws IOException {
                if (remaining <= 0) {
                    return -1;
                }
                int value = raf.read();
                if (value < 0) {
                    remaining = 0;
                    return -1;
                }
                remaining--;
                return value;
            }

            @Override
            public int read(byte[] b, int off, int len) throws IOException {
                if (remaining <= 0) {
                    return -1;
                }
                int toRead = (int) Math.min(len, remaining);
                int read = raf.read(b, off, toRead);
                if (read < 0) {
                    remaining = 0;
                    return -1;
                }
                remaining -= read;
                return read;
            }

            @Override
            public void close() throws IOException {
                raf.close();
            }
        };

        return new InputStreamResource(limitedStream) {
            @Override
            public long contentLength() {
                return length;
            }
        };
    }
}
