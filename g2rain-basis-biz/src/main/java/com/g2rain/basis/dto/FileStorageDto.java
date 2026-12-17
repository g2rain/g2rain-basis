package com.g2rain.basis.dto;

import com.g2rain.common.model.BaseDto;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import com.g2rain.common.validation.CreateGroup;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 租户存储配置表查询DTO
 * 表名: file_storage
 *
 * @author G2rain Generator
 */
@Setter
@Getter
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Schema(description = "租户存储配置表 DTO")
public class FileStorageDto extends BaseDto {

    /**
     * 机构标识（租户机构）
     */
    @NotNull(groups = CreateGroup.class)
    @Schema(description = "机构标识（租户机构）（新增必填）")
    private Long organId;

    /**
     * 存储名称（同机构唯一）
     */
    @NotBlank(groups = CreateGroup.class)
    @Size(max = 64)
    @Schema(description = "存储名称（同机构唯一）（新增必填）", maxLength = 64)
    private String name;

    /**
     * 存储类型[LOCAL:本地磁盘]
     */
    @NotBlank(groups = CreateGroup.class)
    @Size(max = 32)
    @Schema(description = "存储类型[LOCAL:本地磁盘]（新增必填）", maxLength = 32)
    private String type;

    /**
     * 状态[ACTIVE:有效, INACTIVE:停用]
     */
    @NotBlank(groups = CreateGroup.class)
    @Size(max = 32)
    @Schema(description = "状态[ACTIVE:有效, INACTIVE:停用]（新增必填）", maxLength = 32)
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
    @NotBlank(groups = CreateGroup.class)
    @Size(max = 1073741824)
    @Schema(description = "类型专有配置；LOCAL 为 {\"dir\": \"目录名\"}（新增必填）", maxLength = 1073741824)
    private String config;
}
