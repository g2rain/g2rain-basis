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
 * 文件库查询DTO
 * 表名: file_object
 *
 * @author G2rain Generator
 */
@Setter
@Getter
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Schema(description = "文件库 DTO")
public class FileObjectDto extends BaseDto {

    /**
     * 机构标识（租户机构）
     */
    @NotNull(groups = CreateGroup.class)
    @Schema(description = "机构标识（租户机构）（新增必填）")
    private Long organId;

    /**
     * 上传或生成该文件的用户；系统产生时为空
     */
    @Schema(description = "上传或生成该文件的用户；系统产生时为空")
    private Long userId;

    /**
     * 访问标识（fo_ 前缀 + base62 随机串，不可枚举，区分大小写）
     */
    @NotBlank(groups = CreateGroup.class)
    @Size(max = 40)
    @Schema(description = "访问标识（fo_ 前缀 + base62 随机串，不可枚举，区分大小写）（新增必填）", maxLength = 40)
    private String fileKey;

    /**
     * 文件名（含扩展名）
     */
    @NotBlank(groups = CreateGroup.class)
    @Size(max = 255)
    @Schema(description = "文件名（含扩展名）（新增必填）", maxLength = 255)
    private String name;

    /**
     * 按内容识别的 MIME 类型
     */
    @NotBlank(groups = CreateGroup.class)
    @Size(max = 128)
    @Schema(description = "按内容识别的 MIME 类型（新增必填）", maxLength = 128)
    private String contentType;

    /**
     * 字节数
     */
    @NotNull(groups = CreateGroup.class)
    @Schema(description = "字节数（新增必填）")
    private Long size;

    /**
     * 内容摘要（十六进制）
     */
    @NotBlank(groups = CreateGroup.class)
    @Size(max = 64)
    @Schema(description = "内容摘要（十六进制）（新增必填）", maxLength = 64)
    private String sha256;

    /**
     * 租户存储ID（file_storage.id）；暂存文件为空，位于当前工作区
     */
    @Schema(description = "租户存储ID（file_storage.id）；暂存文件为空，位于当前工作区")
    private Long storageId;

    /**
     * 存储内的相对路径
     */
    @NotBlank(groups = CreateGroup.class)
    @Size(max = 512)
    @Schema(description = "存储内的相对路径（新增必填）", maxLength = 512)
    private String storagePath;

    /**
     * 保留方式[TRANSIENT:暂存（工作区，到期清理）, PERSISTENT:持久（租户存储）]
     */
    @NotBlank(groups = CreateGroup.class)
    @Size(max = 16)
    @Schema(description = "保留方式[TRANSIENT:暂存（工作区，到期清理）, PERSISTENT:持久（租户存储）]（新增必填）", maxLength = 16)
    private String retention;

    /**
     * 公开标识[0:否, 1:是]；公开后可经公开地址免登录访问
     */
    @NotNull(groups = CreateGroup.class)
    @Schema(description = "公开标识[0:否, 1:是]；公开后可经公开地址免登录访问（新增必填）")
    private Byte publicFlag;

    /**
     * 来源[UPLOAD:上传, GENERATED:生成]
     */
    @NotBlank(groups = CreateGroup.class)
    @Size(max = 32)
    @Schema(description = "来源[UPLOAD:上传, GENERATED:生成]（新增必填）", maxLength = 32)
    private String source;
}
