package com.g2rain.basis.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 文件库修改入参
 * 只传要修改的字段，未传的字段不修改。
 * 表名: file_object
 *
 * @author G2rain Generator
 */
@Setter
@Getter
@NoArgsConstructor
@Schema(description = "文件库修改入参")
public class FileObjectEditDto {

    /**
     * 文件标识
     */
    @NotNull
    @Schema(description = "文件标识", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long id;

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
    @Size(max = 40)
    @Schema(description = "访问标识（fo_ 前缀 + base62 随机串，不可枚举，区分大小写）", maxLength = 40)
    private String fileKey;

    /**
     * 文件名（含扩展名）
     */
    @Size(max = 255)
    @Schema(description = "文件名（含扩展名）", maxLength = 255)
    private String name;

    /**
     * 按内容识别的 MIME 类型
     */
    @Size(max = 128)
    @Schema(description = "按内容识别的 MIME 类型", maxLength = 128)
    private String contentType;

    /**
     * 字节数
     */
    @Schema(description = "字节数")
    private Long size;

    /**
     * 内容摘要（十六进制）
     */
    @Size(max = 64)
    @Schema(description = "内容摘要（十六进制）", maxLength = 64)
    private String sha256;

    /**
     * 租户存储ID（file_storage.id）；暂存文件为空，位于当前工作区
     */
    @Schema(description = "租户存储ID（file_storage.id）；暂存文件为空，位于当前工作区")
    private Long storageId;

    /**
     * 存储内的相对路径
     */
    @Size(max = 512)
    @Schema(description = "存储内的相对路径", maxLength = 512)
    private String storagePath;

    /**
     * 保留方式[TRANSIENT:暂存（工作区，到期清理）, PERSISTENT:持久（租户存储）]
     */
    @Size(max = 16)
    @Schema(description = "保留方式[TRANSIENT:暂存（工作区，到期清理）, PERSISTENT:持久（租户存储）]", maxLength = 16)
    private String retention;

    /**
     * 公开标识[0:否, 1:是]；公开后可经公开地址免登录访问
     */
    @Schema(description = "公开标识[0:否, 1:是]；公开后可经公开地址免登录访问")
    private Byte publicFlag;

    /**
     * 来源[UPLOAD:上传, GENERATED:生成]
     */
    @Size(max = 32)
    @Schema(description = "来源[UPLOAD:上传, GENERATED:生成]", maxLength = 32)
    private String source;
}
