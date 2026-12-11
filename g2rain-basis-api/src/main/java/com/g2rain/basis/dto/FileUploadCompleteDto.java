package com.g2rain.basis.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 分片上传完成请求。
 *
 * @author alpha
 * @since 2026/12/11
 */
@Setter
@Getter
@NoArgsConstructor
@Schema(name = "FileUploadCompleteDto", description = "分片上传完成请求")
public class FileUploadCompleteDto {

    @NotBlank
    @Schema(description = "上传凭证", requiredMode = Schema.RequiredMode.REQUIRED)
    private String uploadToken;

    @Schema(description = "来源[UPLOAD:上传, GENERATED:生成]，缺省 UPLOAD", example = "UPLOAD")
    private String source;

    @Schema(description = "公开标识[0:否, 1:是]，缺省 0", example = "0")
    private Byte publicFlag;
}
