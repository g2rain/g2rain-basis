package com.g2rain.basis.vo;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.g2rain.common.model.BaseVo;
import io.swagger.v3.oas.annotations.media.Schema;

import com.g2rain.common.json.ConditionalJsonIgnore;
import com.g2rain.common.json.AdminCompanyCondition;

/**
 * 租户存储配置表返回VO
 * 关联表名: file_storage
 * 功能：封装接口返回数据，继承BaseVo复用基础字段逻辑，隔离数据库实体与前端展示层
 *
 * @author G2rain Generator
 */
@Setter
@Getter
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Schema(description = "租户存储配置表 VO")
public class FileStorageVo extends BaseVo {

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

    /**
     * 删除标识[0:未删除, 1:已删除]
     */
    @Schema(description = "删除标识（0 未删除，1 已删除）", example = "false")
    @ConditionalJsonIgnore(adminCompany = AdminCompanyCondition.TRUE)
    private Boolean deleteFlag;
}