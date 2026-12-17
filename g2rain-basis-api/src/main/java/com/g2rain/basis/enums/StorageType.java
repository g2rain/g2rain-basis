package com.g2rain.basis.enums;

import com.g2rain.common.exception.BusinessException;
import com.g2rain.common.exception.SystemErrorCode;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Arrays;

/**
 * 租户存储类型。
 *
 * @author alpha
 * @since 2026/12/17
 */
@Schema(description = "租户存储类型枚举")
public enum StorageType {

    /**
     * 本地磁盘。
     */
    @Schema(description = "本地磁盘")
    LOCAL;

    /**
     * 校验存储类型名称是否合法。
     *
     * @param name 存储类型名称
     */
    public static void validate(String name) {
        if (Arrays.stream(values()).noneMatch(type -> type.name().equals(name))) {
            throw new BusinessException(SystemErrorCode.PARAM_VAL_INVALID, name);
        }
    }
}
