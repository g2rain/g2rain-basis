package com.g2rain.basis.controller;

import com.g2rain.basis.api.FileObjectApi;
import com.g2rain.basis.dto.FileImportDto;
import com.g2rain.basis.dto.FileObjectAddDto;
import com.g2rain.basis.dto.FileObjectDto;
import com.g2rain.basis.dto.FileObjectEditDto;
import com.g2rain.basis.dto.FileObjectSelectDto;
import com.g2rain.basis.dto.FileTransferDto;
import com.g2rain.basis.dto.FileUploadCompleteDto;
import com.g2rain.basis.dto.FileUploadInitDto;
import com.g2rain.basis.service.FileObjectService;
import com.g2rain.basis.vo.FileObjectVo;
import com.g2rain.basis.vo.FilePartVo;
import com.g2rain.basis.vo.FileTransferVo;
import com.g2rain.basis.vo.FileUploadInitVo;
import com.g2rain.common.exception.SystemErrorCode;
import com.g2rain.common.model.PageData;
import com.g2rain.common.model.PageSelectListDto;
import com.g2rain.common.model.Result;
import com.g2rain.common.utils.Asserts;
import com.g2rain.common.utils.Strings;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.annotation.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 文件库控制器
 * 表名: file_object
 *
 * @author G2rain Generator
 */
@RestController
@RequestMapping("/file_object")
public class FileObjectController implements FileObjectApi {

    @Resource(name = "fileObjectServiceImpl")
    private FileObjectService fileObjectService;

    @Override
    public Result<List<FileObjectVo>> selectList(FileObjectSelectDto selectDto) {
        return Result.success(fileObjectService.selectList(selectDto));
    }

    @Override
    public Result<PageData<FileObjectVo>> selectPage(PageSelectListDto<FileObjectSelectDto> selectDto) {
        return Result.successPage(fileObjectService.selectPage(selectDto));
    }

    @PostMapping("/save")
    @Operation(summary = "新增或更新文件库信息", description = "新增或更新文件库基础信息")
    public Result<Long> save(@RequestBody FileObjectDto dto) {
        return Result.success(fileObjectService.save(dto));
    }

    /**
     * 新增数据。
     *
     * @param dto 新增入参
     * @return 新增记录的主键
     */
    @PostMapping("/add")
    @Operation(summary = "新增文件库", description = "新增文件库，必填字段在请求参数中单独标记")
    public Result<Long> add(@RequestBody @Validated FileObjectAddDto dto) {
        return Result.success(fileObjectService.add(dto));
    }

    /**
     * 修改数据；只传要修改的字段，未传的字段不修改。
     *
     * @param dto 修改入参
     * @return 修改记录的主键
     */
    @PostMapping("/edit")
    @Operation(summary = "修改文件库", description = "修改文件库：只传要修改的字段，未传的字段不修改")
    public Result<Long> edit(@RequestBody @Validated FileObjectEditDto dto) {
        return Result.success(fileObjectService.edit(dto));
    }

    @Override
    public Result<FileObjectVo> upload(MultipartFile file, String source, Byte publicFlag, Long organId,
                                       Long storageId) {
        return Result.success(fileObjectService.upload(file, source, publicFlag, organId, storageId));
    }

    @Override
    public Result<List<FileObjectVo>> selectByIds(List<Long> ids) {
        return Result.success(fileObjectService.selectByIds(ids));
    }

    @Override
    public Result<String> link(Long id) {
        return Result.success(fileObjectService.link(id));
    }

    @Override
    public Result<String> publish(Long id) {
        return Result.success(fileObjectService.publish(id));
    }

    @Override
    public Result<Integer> unpublish(Long id) {
        return Result.success(fileObjectService.unpublish(id));
    }

    @Override
    public Result<Integer> rename(Long id, Map<String, String> body) {
        String name = body.get("name");
        Asserts.isTrue(Strings.isNotBlank(name), SystemErrorCode.PARAM_VAL_INVALID, "name");
        return Result.success(fileObjectService.rename(id, name));
    }

    @Override
    public Result<Integer> delete(Long id) {
        return Result.success(fileObjectService.delete(id));
    }

    @Override
    public ResponseEntity<org.springframework.core.io.Resource> content(Long id) {
        return fileObjectService.content(id);
    }

    @Override
    public Result<FileUploadInitVo> initiateMultipart(FileUploadInitDto dto) {
        return Result.success(fileObjectService.initiateMultipart(dto));
    }

    @Override
    public Result<Integer> uploadPart(String uploadToken, Integer partNumber, MultipartFile file) {
        return Result.success(fileObjectService.uploadPart(uploadToken, partNumber, file));
    }

    @Override
    public Result<List<FilePartVo>> listParts(String uploadToken) {
        return Result.success(fileObjectService.listParts(uploadToken));
    }

    @Override
    public Result<FileObjectVo> completeMultipart(FileUploadCompleteDto dto) {
        return Result.success(fileObjectService.completeMultipart(dto));
    }

    @Override
    public Result<Integer> abortMultipart(String uploadToken) {
        return Result.success(fileObjectService.abortMultipart(uploadToken));
    }

    @Override
    public Result<FileObjectVo> importFromUrl(FileImportDto dto) {
        return Result.success(fileObjectService.importFromUrl(dto));
    }

    @Override
    public Result<List<FileTransferVo>> transfer(FileTransferDto dto) {
        return Result.success(fileObjectService.transfer(dto));
    }

    @GetMapping("/public/{fileKey}")
    @Operation(summary = "公开读文件", description = "免登录；文件须已公开")
    public ResponseEntity<org.springframework.core.io.Resource> openPublic(
        @Parameter(description = "访问标识") @PathVariable String fileKey) {
        return fileObjectService.openPublic(fileKey);
    }

    @GetMapping("/signed/{fileKey}")
    @Operation(summary = "授权读文件", description = "校验签名与过期后返回文件流")
    public ResponseEntity<org.springframework.core.io.Resource> openSigned(
        @Parameter(description = "访问标识") @PathVariable String fileKey,
        @RequestParam("expires") long expires,
        @RequestParam("sign") String sign) {
        return fileObjectService.openSigned(fileKey, expires, sign);
    }
}
