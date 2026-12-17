package com.g2rain.basis.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 按地址导入请求。
 *
 * @author alpha
 * @since 2026/12/17
 */
@Setter
@Getter
@NoArgsConstructor
@Schema(name = "FileImportDto", description = "按地址导入请求")
public class FileImportDto {

    @NotBlank
    @Schema(description = "文件下载地址", example = "https://example.com/a.png")
    private String url;

    @NotBlank
    @Schema(description = "文件名（含扩展名）", example = "a.png")
    private String name;

    @Schema(description = "来源，缺省 UPLOAD")
    private String source;
}
