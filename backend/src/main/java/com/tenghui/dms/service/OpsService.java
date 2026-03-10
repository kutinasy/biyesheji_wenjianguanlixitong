package com.tenghui.dms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tenghui.dms.common.BusinessException;
import com.tenghui.dms.common.ErrorCodes;
import com.tenghui.dms.common.PageGuard;
import com.tenghui.dms.config.BackupProperties;
import com.tenghui.dms.config.StorageProperties;
import com.tenghui.dms.dto.BackupCreateRequest;
import com.tenghui.dms.dto.BackupRestoreRequest;
import com.tenghui.dms.dto.PageData;
import com.tenghui.dms.entity.OpsBackupRecord;
import com.tenghui.dms.mapper.DocFileMapper;
import com.tenghui.dms.mapper.OpsBackupRecordMapper;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class OpsService {

    private final BackupProperties backupProperties;
    private final StorageProperties storageProperties;
    private final DataSourceProperties dataSourceProperties;
    private final OpsBackupRecordMapper backupRecordMapper;
    private final DocFileMapper docFileMapper;

    public OpsBackupRecord createBackup(BackupCreateRequest request, Long operatorUserId) {
        boolean includeDb = Boolean.TRUE.equals(request.getIncludeDb());
        boolean includeStorage = Boolean.TRUE.equals(request.getIncludeStorage());
        if (!includeDb && !includeStorage) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "Select at least one backup target: database or storage");
        }

        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS"));
        String suffix = Long.toUnsignedString(UUID.randomUUID().getMostSignificantBits(), 36);
        if (suffix.length() > 6) {
            suffix = suffix.substring(0, 6);
        }
        String backupName = "backup_" + ts + "_" + suffix;
        Path backupDir = Path.of(backupProperties.getRootPath(), backupName);
        Path dbDumpPath = backupDir.resolve("db_dump.sql");
        Path dbErrPath = backupDir.resolve("db_dump.err.log");
        Path storageZipPath = backupDir.resolve("storage.zip");

        OpsBackupRecord record = new OpsBackupRecord();
        record.setBackupName(backupName);
        record.setBackupPath(backupDir.toString());
        record.setIncludeDbFlag(includeDb ? 1 : 0);
        record.setIncludeStorageFlag(includeStorage ? 1 : 0);
        record.setBackupStatus("SUCCESS");
        record.setCreatedBy(operatorUserId);
        record.setCreatedAt(LocalDateTime.now());
        record.setRemark(trimRemark(request.getRemark()));

        try {
            Files.createDirectories(backupDir);
            if (record.getIncludeDbFlag() == 1) {
                backupDatabase(dbDumpPath, dbErrPath);
            }
            if (record.getIncludeStorageFlag() == 1) {
                backupStorage(storageZipPath);
            }
            writeMeta(backupDir.resolve("meta.txt"), record, operatorUserId);
        } catch (Exception e) {
            record.setBackupStatus("FAILED");
            record.setRemark(mergeRemark(record.getRemark(), "Backup failed: " + e.getMessage()));
        }

        backupRecordMapper.insert(record);
        return record;
    }

    public Map<String, Object> restoreBackup(BackupRestoreRequest request, Long operatorUserId) {
        String backupName = sanitizeBackupName(request.getBackupName());
        OpsBackupRecord record = backupRecordMapper.selectOne(new LambdaQueryWrapper<OpsBackupRecord>()
            .eq(OpsBackupRecord::getBackupName, backupName)
            .orderByDesc(OpsBackupRecord::getId)
            .last("limit 1"));
        Path backupDir = resolveBackupDirectory(record, backupName);

        boolean restoreDb = Boolean.TRUE.equals(request.getRestoreDb());
        boolean restoreStorage = Boolean.TRUE.equals(request.getRestoreStorage());
        if (!restoreDb && !restoreStorage) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "Select at least one restore target");
        }

        Path dbDumpPath = backupDir.resolve("db_dump.sql");
        Path dbErrPath = backupDir.resolve("db_restore.err.log");
        Path storageZipPath = backupDir.resolve("storage.zip");
        List<String> restoredParts = new ArrayList<>();

        try {
            if (restoreDb) {
                if (!Files.exists(dbDumpPath)) {
                    if (record != null && record.getIncludeDbFlag() != null && record.getIncludeDbFlag() == 0) {
                        throw new BusinessException(ErrorCodes.BAD_REQUEST, "This backup does not include database. Uncheck restoreDb and retry");
                    }
                    throw new BusinessException(ErrorCodes.NOT_FOUND, "婵犮垼娉涘ú锝夊船閵堝棛鈻旀い鎾寸箘閻熸繈鎮楀☉娅亜锕㈤鍫濇瀬闁绘鐗嗙粊锕傚箹鐎涙ɑ灏伴柡瀣暞缁? db_dump.sql");
                }
                restoreDatabase(dbDumpPath, dbErrPath);
                restoredParts.add("db");
            }
            if (restoreStorage) {
                if (!Files.exists(storageZipPath)) {
                    if (record != null && record.getIncludeStorageFlag() != null && record.getIncludeStorageFlag() == 0) {
                        throw new BusinessException(ErrorCodes.BAD_REQUEST, "This backup does not include storage files. Uncheck restoreStorage and retry");
                    }
                    throw new BusinessException(ErrorCodes.NOT_FOUND, "婵犮垼娉涘ú锝夊船閵堝棛鈻旀い鎾寸箘閻熸繈鎮楀☉娅亜锕㈤鍡忓亾濞戞顏堝磻瀹ュ鍌ㄩ悗锝庡墰缁辨岸鏌? storage.zip");
                }
                restoreStorage(storageZipPath);
                restoredParts.add("storage");
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ErrorCodes.INTERNAL_ERROR, "闂佽鍘归崹褰捤囬崣澶婄窞閺夊牜鍋夎: " + e.getMessage());
        }

        Map<String, Object> result = new HashMap<>();
        result.put("backupName", backupName);
        result.put("backupPath", backupDir.toString());
        result.put("restoredParts", restoredParts);
        result.put("operatorUserId", operatorUserId);
        result.put("restoredAt", LocalDateTime.now());
        return result;
    }

    public PageData<OpsBackupRecord> listBackupRecords(long pageNo, long pageSize) {
        PageGuard.validate(pageNo, pageSize);
        Page<OpsBackupRecord> page = backupRecordMapper.selectPage(
            new Page<>(pageNo, pageSize),
            new LambdaQueryWrapper<OpsBackupRecord>().orderByDesc(OpsBackupRecord::getCreatedAt)
        );
        return PageData.<OpsBackupRecord>builder()
            .total(page.getTotal())
            .pageNo(page.getCurrent())
            .pageSize(page.getSize())
            .records(page.getRecords())
            .build();
    }

    public OpsBackupRecord updateBackupRemark(Long backupId, String remark) {
        if (backupId == null || backupId <= 0) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "Invalid backup id");
        }
        OpsBackupRecord record = backupRecordMapper.selectById(backupId);
        if (record == null) {
            throw new BusinessException(ErrorCodes.NOT_FOUND, "Backup record not found");
        }
        record.setRemark(trimRemark(remark));
        backupRecordMapper.updateById(record);
        return record;
    }

    public Map<String, Object> storageUsage() {
        Map<String, Object> result = new HashMap<>();
        result.put("storageRoot", storageProperties.getRootPath());
        result.put("fileRows", docFileMapper.selectCount(null));
        result.put("timestamp", LocalDateTime.now());
        return result;
    }

    private void backupDatabase(Path dumpPath, Path errPath) throws IOException, InterruptedException {
        DbConnInfo conn = parseDataSource();
        String mysqlDump = resolveExecutable(backupProperties.getMysqlDumpPath(), defaultMysqlDumpPath(), "mysqldump");
        List<String> command = List.of(
            mysqlDump,
            "--single-transaction",
            "--set-gtid-purged=OFF",
            "--default-character-set=utf8mb4",
            "-h", conn.host(),
            "-P", String.valueOf(conn.port()),
            "-u", conn.username(),
            "-p" + conn.password(),
            conn.database()
        );
        runProcess(command, dumpPath, errPath, "Database backup failed");
    }

    private void restoreDatabase(Path dumpPath, Path errPath) throws IOException, InterruptedException {
        DbConnInfo conn = parseDataSource();
        String mysqlClient = resolveExecutable(backupProperties.getMysqlClientPath(), defaultMysqlClientPath(), "mysql");
        List<String> command = List.of(
            mysqlClient,
            "--default-character-set=utf8mb4",
            "-h", conn.host(),
            "-P", String.valueOf(conn.port()),
            "-u", conn.username(),
            "-p" + conn.password(),
            conn.database()
        );
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.redirectInput(dumpPath.toFile());
        builder.redirectError(errPath.toFile());
        Process process = builder.start();
        int exitCode;
        try {
            exitCode = process.waitFor();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw e;
        }
        if (exitCode != 0) {
            throw new BusinessException(ErrorCodes.INTERNAL_ERROR,
                "闂佽桨鑳舵晶妤€鐣垫担瑙勫劅闁瑰墽绻濋崚鎺戭熆鐠鸿櫣孝闁靛洦鍨归幏? " + readSmallFile(errPath));
        }
    }

    private void backupStorage(Path zipPath) throws IOException {
        Path sourceRoot = Path.of(storageProperties.getRootPath());
        if (!Files.exists(sourceRoot)) {
            Files.createDirectories(sourceRoot);
        }
        Files.createDirectories(zipPath.getParent());

        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zipPath))) {
            try (Stream<Path> stream = Files.walk(sourceRoot)) {
                stream.filter(Files::isRegularFile).forEach(path -> {
                    Path relative = sourceRoot.relativize(path);
                    ZipEntry entry = new ZipEntry(relative.toString().replace("\\", "/"));
                    try {
                        zos.putNextEntry(entry);
                        Files.copy(path, zos);
                        zos.closeEntry();
                    } catch (IOException e) {
                        throw new BackupRuntimeException(e);
                    }
                });
            } catch (BackupRuntimeException e) {
                throw (IOException) e.getCause();
            }
        }
    }

    private void restoreStorage(Path zipPath) throws IOException {
        Path storageRoot = Path.of(storageProperties.getRootPath());
        if (Files.exists(storageRoot)) {
            clearDirectory(storageRoot);
        } else {
            Files.createDirectories(storageRoot);
        }

        try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(zipPath))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    zis.closeEntry();
                    continue;
                }
                Path target = storageRoot.resolve(entry.getName()).normalize();
                if (!target.startsWith(storageRoot)) {
                    throw new BusinessException(ErrorCodes.BAD_REQUEST, "闂佸憡锚椤戝洨绱撴径鎰闁告侗鍘奸惁鍫曟煕濮樼厧浜版繛纰变簻閳绘棃寮撮敍鍕敶閻? " + entry.getName());
                }
                Files.createDirectories(target.getParent());
                try (OutputStream os = Files.newOutputStream(target)) {
                    zis.transferTo(os);
                }
                zis.closeEntry();
            }
        }
    }

    private void clearDirectory(Path dir) throws IOException {
        Files.walkFileTree(dir, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.deleteIfExists(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path folder, IOException exc) throws IOException {
                if (!folder.equals(dir)) {
                    Files.deleteIfExists(folder);
                }
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private void writeMeta(Path metaPath, OpsBackupRecord record, Long operatorUserId) throws IOException {
        List<String> lines = List.of(
            "backupName=" + record.getBackupName(),
            "createdAt=" + LocalDateTime.now(),
            "createdBy=" + operatorUserId,
            "includeDb=" + record.getIncludeDbFlag(),
            "includeStorage=" + record.getIncludeStorageFlag(),
            "storageRoot=" + storageProperties.getRootPath(),
            "remark=" + (record.getRemark() == null ? "" : record.getRemark())
        );
        Files.write(metaPath, lines, StandardCharsets.UTF_8);
    }

    private void runProcess(List<String> command, Path stdOut, Path errOut, String errorPrefix)
        throws IOException, InterruptedException {
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.redirectOutput(stdOut.toFile());
        builder.redirectError(errOut.toFile());
        Process process = builder.start();
        int exitCode;
        try {
            exitCode = process.waitFor();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw e;
        }
        if (exitCode != 0) {
            throw new BusinessException(ErrorCodes.INTERNAL_ERROR, errorPrefix + ": " + readSmallFile(errOut));
        }
    }

    private String readSmallFile(Path path) {
        try {
            if (!Files.exists(path)) {
                return "No error output available";
            }
            String content = Files.readString(path, StandardCharsets.UTF_8);
            if (!StringUtils.hasText(content)) {
                return "Command failed with empty error output";
            }
            return trimRemark(content.replace("\r", " ").replace("\n", " "));
        } catch (Exception ignored) {
            return "Failed to read error log";
        }
    }

    private String resolveExecutable(String configuredPath, String defaultPath, String fallbackCommand) {
        if (StringUtils.hasText(configuredPath)) {
            return configuredPath.trim();
        }
        if (StringUtils.hasText(defaultPath) && Files.exists(Path.of(defaultPath))) {
            return defaultPath;
        }
        return fallbackCommand;
    }

    private String defaultMysqlDumpPath() {
        return "C:/Program Files/MySQL/MySQL Server 8.0/bin/mysqldump.exe";
    }

    private String defaultMysqlClientPath() {
        return "C:/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe";
    }

    private DbConnInfo parseDataSource() {
        String url = dataSourceProperties.getUrl();
        if (!StringUtils.hasText(url) || !url.startsWith("jdbc:mysql://")) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "闂佽桨鑳舵晶妤€鐣垫担绯曟敠闁诡剛鐖闂佸搫绉堕崢褏妲愰埄鍐枖鐎广儱妫欓弳婊堟煙? " + url);
        }
        String body = url.substring("jdbc:".length());
        try {
            URI uri = new URI(body);
            String host = uri.getHost();
            int port = uri.getPort() > 0 ? uri.getPort() : 3306;
            String path = uri.getPath();
            if (!StringUtils.hasText(path) || path.length() < 2) {
                throw new BusinessException(ErrorCodes.BAD_REQUEST, "闂佸搫鍟版慨鐢垫兜閸撲焦鍠嗛柨婵嗘閳ь兛绮欏顐︽偋閸繄銈﹂柟鐓庣摠閹告悂骞? " + url);
            }
            String database = path.substring(1);
            String username = dataSourceProperties.getUsername();
            String password = dataSourceProperties.getPassword();
            if (!StringUtils.hasText(username)) {
                throw new BusinessException(ErrorCodes.BAD_REQUEST, "闂佽桨鑳舵晶妤€鐣垫担瑙勫劅闁规崘鍩栭弳蹇涙煙閺夋垵妲婚柟顔芥礃缁嬪鎼归崗澶嬫櫈");
            }
            if (!StringUtils.hasText(password)) {
                throw new BusinessException(ErrorCodes.BAD_REQUEST, "Database password is empty");
            }
            return new DbConnInfo(host, port, database, username, password);
        } catch (URISyntaxException e) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "闂佽桨鑳舵晶妤€鐣垫担绯曟敠闁诡剛鐖闁荤喐鐟辩徊楣冩倵閼恒儱绶為弶鍫亯琚? " + e.getMessage());
        }
    }

    private String trimRemark(String text) {
        if (text == null) {
            return null;
        }
        String normalized = text.trim();
        if (normalized.isEmpty()) {
            return null;
        }
        return normalized.length() <= 500 ? normalized : normalized.substring(0, 500);
    }

    private String mergeRemark(String baseRemark, String appendRemark) {
        String base = trimRemark(baseRemark);
        String append = trimRemark(appendRemark);
        if (!StringUtils.hasText(base)) {
            return append;
        }
        if (!StringUtils.hasText(append)) {
            return base;
        }
        return trimRemark(base + " | " + append);
    }

    private Path resolveBackupDirectory(OpsBackupRecord record, String backupName) {
        Path fallback = Path.of(backupProperties.getRootPath(), backupName);
        if (record == null) {
            if (!Files.exists(fallback)) {
                throw new BusinessException(ErrorCodes.NOT_FOUND, "婵犮垼娉涘ú锝夊船閵堝洦濯奸柡澶庢硶缁夊灝鈽夐幘宕囆㈤柣掳鍔戝畷鐑藉Ω閵堝洨鎳嶉梺鐑╂櫓閸犳牜绱炲鍡欌枖鐎广儱鎳愰幗鐘绘煕? " + backupName);
            }
            return fallback;
        }

        Path fromRecord = Path.of(record.getBackupPath());
        if (Files.exists(fromRecord)) {
            return fromRecord;
        }
        if (Files.exists(fallback)) {
            return fallback;
        }
        throw new BusinessException(ErrorCodes.NOT_FOUND, "婵犮垼娉涘ú锝夊船閵堝鍎庢い鏃囧亹缁夊灝鈽夐幘宕囆㈤柣掳鍔戝畷? " + record.getBackupPath());
    }

    private String sanitizeBackupName(String rawName) {
        if (!StringUtils.hasText(rawName)) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "backupName cannot be empty");
        }
        String name = rawName.trim();
        if (!name.matches("[A-Za-z0-9_-]+")) {
            throw new BusinessException(ErrorCodes.BAD_REQUEST, "backupName format is invalid");
        }
        return name;
    }

    private record DbConnInfo(String host, int port, String database, String username, String password) {
    }

    private static final class BackupRuntimeException extends RuntimeException {
        private BackupRuntimeException(Throwable cause) {
            super(cause);
        }
    }
}
