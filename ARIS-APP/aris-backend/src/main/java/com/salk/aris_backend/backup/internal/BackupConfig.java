package com.salk.aris_backend.backup.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "backup")
public record BackupConfig(
        boolean enabled,
        String cron,
        int retentionCount,
        String dir
) {
    public BackupConfig {
        if (dir == null || dir.isBlank()) dir = "/backups";
        if (cron == null || cron.isBlank()) cron = "0 0 2 * * *";
        if (retentionCount <= 0) retentionCount = 14;
    }
}
