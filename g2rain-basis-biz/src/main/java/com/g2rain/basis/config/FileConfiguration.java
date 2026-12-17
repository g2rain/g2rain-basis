package com.g2rain.basis.config;

import com.g2rain.basis.dao.FileStorageDao;
import com.g2rain.basis.storage.FileStorage;
import com.g2rain.basis.storage.StorageRegistry;
import com.g2rain.basis.storage.local.LocalFileStorage;
import com.g2rain.common.utils.Strings;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 注册文件库配置与存储实例。
 *
 * @author alpha
 * @since 2026/12/11
 */
@Configuration
@EnableConfigurationProperties(FileProperties.class)
public class FileConfiguration {

    private static final int PLATFORM_MAX_LENGTH = 32;

    @Bean
    public StorageRegistry storageRegistry(FileProperties properties, FileStorageDao fileStorageDao) {
        return buildRegistry(properties, fileStorageDao);
    }

    /**
     * 校验配置并构建注册表（测试可直接调用）。
     *
     * @param properties     文件库配置
     * @param fileStorageDao 租户存储 DAO
     * @return 注册表
     */
    public static StorageRegistry buildRegistry(FileProperties properties, FileStorageDao fileStorageDao) {
        FileProperties.Storage storage = properties.getStorage();
        Map<String, FileStorage> storages = new HashMap<>();
        List<FileProperties.Local> locals = storage.getLocal();
        for (FileProperties.Local config : locals) {
            String platform = requireValidPlatform(config.getPlatform());
            FileStorage previous = storages.putIfAbsent(platform, new LocalFileStorage(Path.of(config.getRoot())));
            if (Objects.nonNull(previous)) {
                throw new IllegalStateException("duplicate file storage platform: " + platform);
            }
        }
        String workspace = storage.getWorkspace();
        if (Strings.isBlank(workspace) || !storages.containsKey(workspace)) {
            throw new IllegalStateException("workspace not configured: " + workspace);
        }
        return new StorageRegistry(storages, workspace, fileStorageDao, properties.getTenantRoot(),
            properties.getTenantCache());
    }

    private static String requireValidPlatform(String platform) {
        if (Strings.isBlank(platform)) {
            throw new IllegalStateException("file storage platform must not be blank");
        }
        if (platform.length() > PLATFORM_MAX_LENGTH) {
            throw new IllegalStateException("file storage platform exceeds " + PLATFORM_MAX_LENGTH + " chars: " + platform);
        }
        return platform;
    }
}
