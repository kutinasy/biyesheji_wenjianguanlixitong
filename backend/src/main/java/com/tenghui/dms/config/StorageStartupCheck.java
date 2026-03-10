package com.tenghui.dms.config;

import com.tenghui.dms.common.BusinessException;
import com.tenghui.dms.common.ErrorCodes;
import java.nio.file.Files;
import java.nio.file.Path;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StorageStartupCheck implements ApplicationRunner {

    private final StorageProperties storageProperties;
    private final BackupProperties backupProperties;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        ensureWritableDirectory(storageProperties.getRootPath(), "storage.root-path");
        ensureWritableDirectory(backupProperties.getRootPath(), "backup.root-path");
    }

    private void ensureWritableDirectory(String rawPath, String configKey) throws Exception {
        if (rawPath == null || rawPath.isBlank()) {
            throw new BusinessException(ErrorCodes.INTERNAL_ERROR, configKey + " is blank");
        }
        Path path = Path.of(rawPath);
        if (!Files.exists(path)) {
            Files.createDirectories(path);
        }
        if (!Files.isWritable(path)) {
            throw new BusinessException(ErrorCodes.INTERNAL_ERROR,
                configKey + " is not writable: " + path.toAbsolutePath());
        }
    }
}
