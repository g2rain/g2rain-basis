package com.g2rain.basis.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 分片上传初始化请求。
 *
 * @author alpha
 * @since 2026/12/11
 */
@Setter
@Getter
@NoArgsConstructor
@Schema(name = "FileUploadInitDto", description = "分片上传初始化请求")
public class FileUploadInitDto {

    @NotBlank
    @Schema(description = "文件名（含扩展名）", example = "report.pdf")
    private String name;

    @NotNull
    @Positive
    @Schema(description = "文件总字节数", example = "10485760")
    private Long size;

    @Schema(description = "所属机构；仅平台管理组织代其他机构上传时填写")
    private Long organId;

    @Schema(description = "租户存储 ID；不传则写入工作区")
    private Long storageId;
}
