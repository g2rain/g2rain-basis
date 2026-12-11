package com.g2rain.basis.storage;

import com.g2rain.basis.enums.BasisErrorCode;
import com.g2rain.common.exception.BusinessException;

import java.util.Map;
import java.util.Objects;

/**
 * 按实例名取 {@link FileStorage}；缺省实例取自配置。
 *
 * @author alpha
 * @since 2026/12/11
 */
public class StorageRegistry {

    private final Map<String, FileStorage> storages;

    private final String defaultPlatform;

    public StorageRegistry(Map<String, FileStorage> storages, String defaultPlatform) {
        this.storages = Map.copyOf(storages);
        this.defaultPlatform = defaultPlatform;
    }

    /**
     * @return 配置的缺省存储
     */
    public FileStorage current() {
        return of(defaultPlatform);
    }

    /**
     * 按实例名取实现。
     *
     * @param platform 存储实例名
     * @return 对应实现
     */
    public FileStorage of(String platform) {
        FileStorage storage = storages.get(platform);
        return Objects.requireNonNull(storage, () -> "file storage not found: " + platform);
    }

    /**
     * 按实例名取分片能力；不支持则报错。
     *
     * @param platform 存储实例名
     * @return 分片存储实现
     */
    public MultipartStorage multipart(String platform) {
        FileStorage storage = of(platform);
        if (!(storage instanceof MultipartStorage multipartStorage)) {
            throw new BusinessException(BasisErrorCode.FILE_MULTIPART_UNSUPPORTED);
        }
        return multipartStorage;
    }
}
