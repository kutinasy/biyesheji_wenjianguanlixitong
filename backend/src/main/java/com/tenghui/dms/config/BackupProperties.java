package com.tenghui.dms.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "backup")
public class BackupProperties {

    private String rootPath;
    private String mysqlDumpPath;
    private String mysqlClientPath;
}
