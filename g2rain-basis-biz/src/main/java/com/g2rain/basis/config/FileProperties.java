package com.g2rain.basis.config;

import lombok.AccessLevel;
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

    /**
     * 租户本地存储根目录。
     */
    private String tenantRoot = "./data/tenants";

    /**
     * 租户存储实例缓存。
     */
    private TenantCache tenantCache = new TenantCache();

    /**
     * 工作区保留策略（与 {@code storage.workspace} 实例名无关）。
     */
    private Workspace workspace = new Workspace();

    /**
     * 暂存文件清理。
     */
    private Cleanup cleanup = new Cleanup();

    /**
     * 按地址导入（yaml 键 {@code import}）。
     */
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private Import importConfig = new Import();

    public Import getImport() {
        return importConfig;
    }

    public void setImport(Import importConfig) {
        this.importConfig = importConfig;
    }

    @Getter
    @Setter
    public static class Storage {

        /**
         * 工作区存储实例名。
         */
        private String workspace = "local-main";

        /**
         * 本地磁盘实例列表。
         */
        private List<Local> local = new ArrayList<>();
    }

    @Getter
    @Setter
    public static class Local {

        /**
         * 实例名（工作区配置中的 platform）。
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

    @Getter
    @Setter
    public static class TenantCache {

        /**
         * 租户存储实例缓存条数上限。
         */
        private long maxSize = 100;

        /**
         * 租户存储实例空闲淘汰时间。
         */
        private Duration expireAfterAccess = Duration.ofMinutes(30);
    }

    @Getter
    @Setter
    public static class Workspace {

        /**
         * 暂存文件保留时长。
         */
        private Duration ttl = Duration.ofDays(30);
    }

    @Getter
    @Setter
    public static class Cleanup {

        /**
         * 清理任务 cron（Spring 六段式），缺省每天 03:00。
         */
        private String cron = "0 0 3 * * *";

        /**
         * 每批清理条数上限。
         */
        private int batchSize = 100;
    }

    @Getter
    @Setter
    public static class Import {

        /**
         * 单文件上限，缺省与分片上传一致。
         */
        private DataSize maxSize = DataSize.ofGigabytes(2);

        /**
         * 连接超时。
         */
        private Duration connectTimeout = Duration.ofSeconds(5);

        /**
         * 读取超时。
         */
        private Duration readTimeout = Duration.ofSeconds(60);

        /**
         * 手动跟随重定向的跳数上限。
         */
        private int maxRedirects = 5;
    }
}
