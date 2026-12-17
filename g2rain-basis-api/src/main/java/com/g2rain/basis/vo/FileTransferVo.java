package com.g2rain.basis.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 单个文件的转存结果。
 *
 * @author alpha
 * @since 2026/12/17
 */
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "FileTransferVo", description = "转存结果")
public class FileTransferVo {

    @Schema(description = "文件 ID")
    private Long fileId;

    @Schema(description = "是否实际发生转存")
    private Boolean transferred;
}
