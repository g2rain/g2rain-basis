package com.g2rain.basis.dto;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.g2rain.common.model.BaseSelectListDto;
import io.swagger.v3.oas.annotations.media.Schema;


/**
 * 租户存储配置表查询入参DTO
 * 用于FileStorageDao.selectList方法的条件筛选
 * 表名: file_storage
 *
 * @author G2rain Generator
 */
@Setter
@Getter
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Schema(description = "租户存储配置表查询入参 DTO")
public class FileStorageSelectDto extends BaseSelectListDto {

    /**
     * 机构标识（租户机构）
     */
    @Schema(description = "机构标识（租户机构）")
    private Long organId;

    /**
     * 存储名称（同机构唯一）
     */
    @Schema(description = "存储名称（同机构唯一）")
    private String name;

    /**
     * 存储类型[LOCAL:本地磁盘]
     */
    @Schema(description = "存储类型[LOCAL:本地磁盘]")
    private String type;

    /**
     * 状态[ACTIVE:有效, INACTIVE:停用]
     */
    @Schema(description = "状态[ACTIVE:有效, INACTIVE:停用]")
    private String status;

    /**
     * 说明
     */
    @Schema(description = "说明")
    private String description;

    /**
     * 类型专有配置；LOCAL 为 {"dir": "目录名"}
     */
    @Schema(description = "类型专有配置；LOCAL 为 {\"dir\": \"目录名\"}")
    private String config;
}