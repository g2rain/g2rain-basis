package com.g2rain.basis.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 租户存储配置表修改入参
 * 只传要修改的字段，未传的字段不修改。
 * 表名: file_storage
 *
 * @author G2rain Generator
 */
@Setter
@Getter
@NoArgsConstructor
@Schema(description = "租户存储配置表修改入参")
public class FileStorageEditDto {

    /**
     * 存储配置标识
     */
    @NotNull
    @Schema(description = "存储配置标识", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long id;

    /**
     * 机构标识（租户机构）
     */
    @Schema(description = "机构标识（租户机构）")
    private Long organId;

    /**
     * 存储名称（同机构唯一）
     */
    @Size(max = 64)
    @Schema(description = "存储名称（同机构唯一）", maxLength = 64)
    private String name;

    /**
     * 存储类型[LOCAL:本地磁盘]
     */
    @Size(max = 32)
    @Schema(description = "存储类型[LOCAL:本地磁盘]", maxLength = 32)
    private String type;

    /**
     * 状态[ACTIVE:有效, INACTIVE:停用]
     */
    @Size(max = 32)
    @Schema(description = "状态[ACTIVE:有效, INACTIVE:停用]", maxLength = 32)
    private String status;

    /**
     * 说明
     */
    @Size(max = 512)
    @Schema(description = "说明", maxLength = 512)
    private String description;

    /**
     * 类型专有配置；LOCAL 为 {"dir": "目录名"}
     */
    @Size(max = 1073741824)
    @Schema(description = "类型专有配置；LOCAL 为 {\"dir\": \"目录名\"}", maxLength = 1073741824)
    private String config;
}
