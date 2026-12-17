package com.g2rain.basis.storage;

import com.g2rain.basis.config.FileProperties;
import com.g2rain.basis.dao.FileStorageDao;
import com.g2rain.basis.dao.po.FileObjectPo;
import com.g2rain.basis.dao.po.FileStoragePo;
import com.g2rain.basis.enums.BasisErrorCode;
import com.g2rain.basis.enums.OrganStatus;
import com.g2rain.basis.enums.StorageType;
import com.g2rain.basis.storage.local.LocalFileStorage;
import com.g2rain.common.exception.BusinessException;
import com.g2rain.common.json.JsonCodec;
import com.g2rain.common.json.JsonCodecFactory;
import com.g2rain.common.utils.Strings;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;

/**
 * 工作区与租户存储实例注册表。
 *
 * @author alpha
 * @since 2026/12/11
 */
public class StorageRegistry {

    /**
     * 租户 LOCAL 配置中的目录名键。
     */
    public static final String CONFIG_DIR = "dir";

    private static final JsonCodec JSON = JsonCodecFactory.instance();

    private final Map<String, FileStorage> workspaces;

    private final String workspaceName;

    private final FileStorageDao fileStorageDao;

    private final Path tenantRoot;

    private final Cache<CacheKey, FileStorage> tenantCache;

    public StorageRegistry(Map<String, FileStorage> workspaces,
                           String workspaceName,
                           FileStorageDao fileStorageDao,
                           String tenantRoot,
                           FileProperties.TenantCache tenantCache) {
        this.workspaces = Map.copyOf(workspaces);
        this.workspaceName = workspaceName;
        this.fileStorageDao = fileStorageDao;
        this.tenantRoot = Path.of(tenantRoot).toAbsolutePath().normalize();
        this.tenantCache = Caffeine.newBuilder()
            .maximumSize(tenantCache.getMaxSize())
            .expireAfterAccess(tenantCache.getExpireAfterAccess())
            .build();
    }

    /**
     * @return 工作区存储实例
     */
    public FileStorage workspace() {
        FileStorage storage = workspaces.get(workspaceName);
        return Objects.requireNonNull(storage, () -> "file workspace not found: " + workspaceName);
    }

    /**
     * 按租户存储配置构建实例（写入用）；记录须存在、为 {@code ACTIVE}，且属于指定机构。
     *
     * @param storageId 租户存储 ID
     * @param organId   文件所属机构
     * @return 存储实例
     */
    public FileStorage tenant(Long storageId, Long organId) {
        FileStoragePo record = fileStorageDao.selectById(storageId);
        if (Objects.isNull(record)
            || !OrganStatus.ACTIVE.name().equals(record.getStatus())
            || !Objects.equals(record.getOrganId(), organId)) {
            throw new BusinessException(BasisErrorCode.FILE_STORAGE_UNAVAILABLE, storageId);
        }
        return cached(record);
    }

    /**
     * 按文件记录取存储实例（读、删用）；{@code storageId} 为空取工作区。
     *
     * @param po 文件记录
     * @return 存储实例
     */
    public FileStorage of(FileObjectPo po) {
        Long storageId = po.getStorageId();
        if (Objects.isNull(storageId)) {
            return workspace();
        }
        FileStoragePo record = fileStorageDao.selectByIdWithoutIsolation(storageId);
        if (Objects.isNull(record) || !Objects.equals(record.getOrganId(), po.getOrganId())) {
            throw new BusinessException(BasisErrorCode.FILE_STORAGE_UNAVAILABLE, storageId);
        }
        return cached(record);
    }

    /**
     * 取分片能力；不支持则报错。
     *
     * @param storage 存储实例
     * @return 分片存储实现
     */
    public MultipartStorage multipart(FileStorage storage) {
        if (!(storage instanceof MultipartStorage multipartStorage)) {
            throw new BusinessException(BasisErrorCode.FILE_MULTIPART_UNSUPPORTED);
        }
        return multipartStorage;
    }

    private FileStorage cached(FileStoragePo record) {
        CacheKey key = new CacheKey(record.getId(), record.getVersion());
        return tenantCache.get(key, ignored -> createTenantStorage(record));
    }

    private FileStorage createTenantStorage(FileStoragePo record) {
        if (!StorageType.LOCAL.name().equals(record.getType())) {
            throw new BusinessException(BasisErrorCode.FILE_STORAGE_UNAVAILABLE, record.getId());
        }
        String dir = requireDir(record.getConfig(), record.getId());
        Path root = tenantRoot.resolve(String.valueOf(record.getOrganId())).resolve(dir);
        return new LocalFileStorage(root);
    }

    private static String requireDir(@Nullable String config, Long storageId) {
        Map<String, Object> map = JSON.str2map(config);
        if (Objects.isNull(map)) {
            throw new BusinessException(BasisErrorCode.FILE_STORAGE_UNAVAILABLE, storageId);
        }
        Object value = map.get(CONFIG_DIR);
        if (!(value instanceof String dir) || Strings.isBlank(dir)) {
            throw new BusinessException(BasisErrorCode.FILE_STORAGE_UNAVAILABLE, storageId);
        }
        return dir;
    }

    private record CacheKey(Long id, Integer version) {

    }
}
