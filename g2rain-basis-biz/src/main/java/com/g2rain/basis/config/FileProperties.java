package com.g2rain.basis.config;

import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * 文件库配置 {@code g2rain.basis.file}。
 *
 * @author alpha
 * @since 2026/12/11
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "g2rain.basis.file")
public class FileProperties {

    /**
     * 存储实例配置。
     */
    private Storage storage = new Storage();

    /**
     * 单文件上限（直接上传）。
     */
    private DataSize maxSize = DataSize.ofMegabytes(10);

    /**
     * 授权链接有效期。
     */
    private Duration linkTtl = Duration.ofHours(1);

    /**
     * 公开链接缓存时长。
     */
    private Duration publicMaxAge = Duration.ofDays(7);

    /**
     * 授权链接与上传凭证签名密钥（Base64）；未配置时签发报错。
     */
    @Nullable
    private String signKey;

    /**
     * 对外地址前缀（网关上 basis 的访问前缀，可写完整域名）。
     */
    private String baseUrl = "/basis";

    /**
     * 按 ID 批量查询上限。
     */
    private int maxBatch = 200;

    /**
     * 分片上传配置。
     */
    private Multipart multipart = new Multipart();

    @Getter
    @Setter
    public static class Storage {

        /**
         * 缺省存储实例名。
         */
        private String defaultPlatform = "local-main";

        /**
         * 本地磁盘实例列表。
         */
        private List<Local> local = new ArrayList<>();
    }

    @Getter
    @Setter
    public static class Local {

        /**
         * 实例名（写入 {@code file_object.storage}）。
         */
        private String platform;

        /**
         * 本地根目录。
         */
        private String root = "./data/files";
    }

    @Getter
    @Setter
    public static class Multipart {

        /**
         * 分片上传的单文件上限。
         */
        private DataSize maxSize = DataSize.ofGigabytes(2);

        /**
         * 分片大小（最后一片可小于它）。
         */
        private DataSize partSize = DataSize.ofMegabytes(5);

        /**
         * 分片上传凭证有效期。
         */
        private Duration ttl = Duration.ofHours(24);
    }
}
