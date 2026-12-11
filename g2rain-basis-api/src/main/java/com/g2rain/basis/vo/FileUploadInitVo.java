package com.g2rain.basis.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 分片上传初始化结果。
 *
 * @author alpha
 * @since 2026/12/11
 */
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "FileUploadInitVo", description = "分片上传初始化结果")
public class FileUploadInitVo {

    @Schema(description = "上传凭证")
    private String uploadToken;

    @Schema(description = "分片大小（字节）")
    private Long partSize;
}
