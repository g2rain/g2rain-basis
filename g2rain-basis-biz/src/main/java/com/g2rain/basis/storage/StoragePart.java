package com.g2rain.basis.storage;

/**
 * 已上传的分片信息。
 *
 * @param partNumber 分片号（从 1 开始）
 * @param size       分片字节数
 * @author alpha
 * @since 2026/12/11
 */
public record StoragePart(int partNumber, long size) {

}
