package com.g2rain.basis.enums;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 文件保留方式。
 *
 * @author alpha
 * @since 2026/12/17
 */
@Schema(description = "文件保留方式枚举")
public enum FileRetention {

    /**
     * 暂存（工作区，到期清理）。
     */
    @Schema(description = "暂存")
    TRANSIENT,

    /**
     * 持久（租户存储）。
     */
    @Schema(description = "持久")
    PERSISTENT
}
