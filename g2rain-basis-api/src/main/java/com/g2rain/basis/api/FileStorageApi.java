package com.g2rain.basis.api;

import com.g2rain.common.model.PageData;
import com.g2rain.common.model.PageSelectListDto;
import com.g2rain.common.model.Result;
import com.g2rain.basis.dto.FileStorageSelectDto;
import com.g2rain.basis.vo.FileStorageVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;


/**
 * 租户存储配置表API接口
 * 表名: file_storage
 *
 * @author G2rain Generator
 */
@Tag(name = "租户存储配置表", description = "租户存储配置表相关接口")
public interface FileStorageApi {

    /**
     * 根据条件查询列表
     *
     * @param selectDto 查询条件 DTO
     * @return 数据列表
     */
    @GetMapping("/list")
    @Operation(summary = "查询租户存储配置表列表", description = "根据查询条件返回租户存储配置表列表")
    Result<List<FileStorageVo>> selectList(FileStorageSelectDto selectDto);

    /**
     * 根据条件分页查询
     *
     * @param selectDto 查询条件DTO（包含分页参数）
     * @return 分页数据
     */
    @GetMapping("/page")
    @Operation(summary = "分页查询租户存储配置表列表", description = "分页查询租户存储配置表列表")
    Result<PageData<FileStorageVo>> selectPage(PageSelectListDto<FileStorageSelectDto> selectDto);
}