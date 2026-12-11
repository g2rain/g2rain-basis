package com.g2rain.basis.storage;

import java.io.InputStream;

/**
 * 文件存储实现：整文件读写删除。
 *
 * @author alpha
 * @since 2026/12/11
 */
public interface FileStorage {

    /**
     * @return 存储实例名（配置中的 platform）
     */
    String platform();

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
}
