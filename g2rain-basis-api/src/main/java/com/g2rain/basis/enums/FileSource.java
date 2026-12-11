package com.g2rain.basis.enums;

import com.g2rain.common.exception.BusinessException;
import com.g2rain.common.exception.SystemErrorCode;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Arrays;

/**
 * 文件来源。
 *
 * @author alpha
 * @since 2026/12/11
 */
@Schema(description = "文件来源枚举")
public enum FileSource {

    /**
     * 用户或客户端上传。
     */
    @Schema(description = "上传")
    UPLOAD,

    /**
     * 系统或服务生成。
     */
    @Schema(description = "生成")
    GENERATED;

    /**
     * 校验来源名称是否合法。
     *
     * @param name 来源名称
     */
    public static void validate(String name) {
        if (Arrays.stream(values()).noneMatch(source -> source.name().equals(name))) {
            throw new BusinessException(SystemErrorCode.PARAM_VAL_INVALID, name);
        }
    }
}
