package com.g2rain.basis.storage;

import java.io.InputStream;
import java.util.List;

/**
 * 支持分片上传的文件存储。
 *
 * @author alpha
 * @since 2026/12/11
 */
public interface MultipartStorage extends FileStorage {

    /**
     * 初始化分片上传。
     *
     * @param path 合并后的目标相对路径
     * @return 分片会话标识
     */
    String initiateParts(String path);

    /**
     * 写入一个分片；同号重传覆盖。
     *
     * @param path       目标相对路径
     * @param uploadId   分片会话标识
     * @param partNumber 分片号（从 1 开始）
     * @param content    分片内容
     */
    void writePart(String path, String uploadId, int partNumber, InputStream content);

    /**
     * 列举已传分片。
     *
     * @param path     目标相对路径
     * @param uploadId 分片会话标识
     * @return 已传分片列表
     */
    List<StoragePart> listParts(String path, String uploadId);

    /**
     * 按分片号顺序合并为 {@code path}，并清理分片目录。
     *
     * @param path     目标相对路径
     * @param uploadId 分片会话标识
     */
    void completeParts(String path, String uploadId);

    /**
     * 取消分片上传，删除分片目录。
     *
     * @param path     目标相对路径
     * @param uploadId 分片会话标识
     */
    void abortParts(String path, String uploadId);
}
