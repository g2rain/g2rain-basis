package com.g2rain.basis.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.g2rain.common.model.BaseVo;
import io.swagger.v3.oas.annotations.media.Schema;
import org.jspecify.annotations.Nullable;

import com.g2rain.common.json.ConditionalJsonIgnore;
import com.g2rain.common.json.AdminCompanyCondition;

import java.time.LocalDateTime;

/**
 * 文件库返回VO
 * 关联表名: file_object
 * 功能：封装接口返回数据，继承BaseVo复用基础字段逻辑，隔离数据库实体与前端展示层
 *
 * @author G2rain Generator
 */
@Setter
@Getter
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Schema(description = "文件库 VO")
public class FileObjectVo extends BaseVo {

    /**
     * 机构标识（租户机构）
     */
    @Schema(description = "机构标识（租户机构）")
    private Long organId;

    /**
     * 上传或生成该文件的用户；系统产生时为空
     */
    @Schema(description = "上传或生成该文件的用户；系统产生时为空")
    private Long userId;

    /**
     * 访问标识（fo_ 前缀 + base62 随机串，不可枚举，区分大小写）
     */
    @Schema(description = "访问标识（fo_ 前缀 + base62 随机串，不可枚举，区分大小写）")
    private String fileKey;

    /**
     * 文件名（含扩展名）
     */
    @Schema(description = "文件名（含扩展名）")
    private String name;

    /**
     * 按内容识别的 MIME 类型
     */
    @Schema(description = "按内容识别的 MIME 类型")
    private String contentType;

    /**
     * 字节数
     */
    @Schema(description = "字节数")
    private Long size;

    /**
     * 内容摘要（十六进制）
     */
    @Schema(description = "内容摘要（十六进制）")
    private String sha256;

    /**
     * 租户存储ID（file_storage.id）；暂存文件为空，位于当前工作区
     */
    @Schema(description = "租户存储ID（file_storage.id）；暂存文件为空，位于当前工作区")
    private Long storageId;

    /**
     * 保留方式[TRANSIENT:暂存（工作区，到期清理）, PERSISTENT:持久（租户存储）]
     */
    @Schema(description = "保留方式[TRANSIENT:暂存（工作区，到期清理）, PERSISTENT:持久（租户存储）]")
    private String retention;

    /**
     * 到期时间；暂存文件为 createTime + workspace.ttl，持久文件为空
     */
    @Nullable
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "到期时间；暂存文件为 createTime + workspace.ttl，持久文件为空")
    private LocalDateTime expireTime;

    /**
     * 公开标识[0:否, 1:是]；公开后可经公开地址免登录访问
     */
    @Schema(description = "公开标识[0:否, 1:是]；公开后可经公开地址免登录访问")
    private Byte publicFlag;

    /**
     * 来源[UPLOAD:上传, GENERATED:生成]
     */
    @Schema(description = "来源[UPLOAD:上传, GENERATED:生成]")
    private String source;

    /**
     * 删除标识[0:未删除, 1:已删除]
     */
    @Schema(description = "删除标识（0 未删除，1 已删除）", example = "false")
    @ConditionalJsonIgnore(adminCompany = AdminCompanyCondition.TRUE)
    private Boolean deleteFlag;
}