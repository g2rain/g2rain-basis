package com.g2rain.basis.storage;

import com.g2rain.basis.enums.BasisErrorCode;
import com.g2rain.common.exception.BusinessException;

import java.io.IOException;
import java.io.InputStream;

/**
 * 文件存储实现：整文件读写删除。
 *
 * @author alpha
 * @since 2026/12/11
 */
public interface FileStorage {

    /**
     * 写入整文件。
     *
     * @param path    存储内相对路径
     * @param content 内容流
     */
    void write(String path, InputStream content);

    /**
     * 打开文件读取流。
     *
     * @param path 存储内相对路径
     * @return 内容流，调用方负责关闭
     */
    InputStream open(String path);

    /**
     * 删除文件。
     *
     * @param path 存储内相对路径
     */
    void delete(String path);

    /**
     * 从另一存储复制对象到本存储的 {@code path}。
     * <p>
     * 缺省流式复制；同类存储可覆盖为服务端拷贝。
     * </p>
     *
     * @param source     源存储
     * @param sourcePath 源相对路径
     * @param path       本存储目标相对路径
     */
    default void copyFrom(FileStorage source, String sourcePath, String path) {
        try (InputStream in = source.open(sourcePath)) {
            write(path, in);
        } catch (IOException ex) {
            throw new BusinessException(BasisErrorCode.FILE_STORAGE_FAILED, ex, path);
        }
    }
}
