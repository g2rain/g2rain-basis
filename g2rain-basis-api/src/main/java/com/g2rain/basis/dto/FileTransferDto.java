package com.g2rain.basis.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * 转存请求。
 *
 * @author alpha
 * @since 2026/12/17
 */
@Setter
@Getter
@NoArgsConstructor
@Schema(name = "FileTransferDto", description = "转存请求")
public class FileTransferDto {

    @NotEmpty
    @Schema(description = "文件 ID 列表")
    private List<Long> fileIds;

    @NotNull
    @Schema(description = "目标租户存储 ID")
    private Long storageId;
}
