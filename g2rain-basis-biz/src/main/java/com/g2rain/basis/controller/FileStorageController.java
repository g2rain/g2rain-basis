package com.g2rain.basis.controller;

import com.g2rain.common.model.PageData;
import com.g2rain.common.model.PageSelectListDto;
import com.g2rain.common.model.Result;
import com.g2rain.basis.api.FileStorageApi;
import com.g2rain.basis.dto.FileStorageAddDto;
import com.g2rain.basis.dto.FileStorageDto;
import com.g2rain.basis.dto.FileStorageEditDto;
import com.g2rain.basis.dto.FileStorageSelectDto;
import com.g2rain.basis.service.FileStorageService;
import com.g2rain.basis.vo.FileStorageVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 租户存储配置表控制器
 * 表名: file_storage
 *
 * @author G2rain Generator
 */
@RestController
@RequestMapping("/file_storage")
public class FileStorageController implements FileStorageApi {

    @Resource(name = "fileStorageServiceImpl")
    private FileStorageService fileStorageService;

    @Override
    public Result<List<FileStorageVo>> selectList(FileStorageSelectDto selectDto) {
        return Result.success(fileStorageService.selectList(selectDto));
    }

    @Override
    public Result<PageData<FileStorageVo>> selectPage(PageSelectListDto<FileStorageSelectDto> selectDto) {
        return Result.successPage(fileStorageService.selectPage(selectDto));
    }

    @PostMapping("/save")
    @Operation(summary = "新增或更新租户存储配置表信息", description = "新增或更新租户存储配置表基础信息")
    public Result<Long> save(@RequestBody FileStorageDto dto) {
        return Result.success(fileStorageService.save(dto));
    }

    /**
     * 新增数据。
     *
     * @param dto 新增入参
     * @return 新增记录的主键
     */
    @PostMapping("/add")
    @Operation(summary = "新增租户存储配置表", description = "新增租户存储配置表，必填字段在请求参数中单独标记")
    public Result<Long> add(@RequestBody @Validated FileStorageAddDto dto) {
        return Result.success(fileStorageService.add(dto));
    }

    /**
     * 修改数据；只传要修改的字段，未传的字段不修改。
     *
     * @param dto 修改入参
     * @return 修改记录的主键
     */
    @PostMapping("/edit")
    @Operation(summary = "修改租户存储配置表", description = "修改租户存储配置表：只传要修改的字段，未传的字段不修改")
    public Result<Long> edit(@RequestBody @Validated FileStorageEditDto dto) {
        return Result.success(fileStorageService.edit(dto));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除租户存储配置表记录", description = "根据主键删除租户存储配置表记录")
    public Result<Integer> delete(@Parameter(description = "租户存储配置表标识") @PathVariable Long id) {
        return Result.success(fileStorageService.delete(id));
    }
}