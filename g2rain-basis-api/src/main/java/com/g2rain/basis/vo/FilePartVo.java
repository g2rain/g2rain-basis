package com.g2rain.basis.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 已上传分片信息。
 *
 * @author alpha
 * @since 2026/12/11
 */
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "FilePartVo", description = "已上传分片信息")
public class FilePartVo {

    @Schema(description = "分片号（从 1 开始）")
    private Integer partNumber;

    @Schema(description = "分片字节数")
    private Long size;
}
