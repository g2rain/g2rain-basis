package com.g2rain.basis.api;

import com.g2rain.basis.dto.FileImportDto;
import com.g2rain.basis.dto.FileObjectSelectDto;
import com.g2rain.basis.dto.FileTransferDto;
import com.g2rain.basis.dto.FileUploadCompleteDto;
import com.g2rain.basis.dto.FileUploadInitDto;
import com.g2rain.basis.vo.FileObjectVo;
import com.g2rain.basis.vo.FilePartVo;
import com.g2rain.basis.vo.FileTransferVo;
import com.g2rain.basis.vo.FileUploadInitVo;
import com.g2rain.common.model.PageData;
import com.g2rain.common.model.PageSelectListDto;
import com.g2rain.common.model.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.service.annotation.DeleteExchange;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.PostExchange;

import java.util.List;
import java.util.Map;


/**
 * 文件库API接口
 * 表名: file_object
 *
 * @author G2rain Generator
 */
@Tag(name = "文件库", description = "文件库相关接口")
public interface FileObjectApi {

    /**
     * 根据条件查询列表
     *
     * @param selectDto 查询条件 DTO
     * @return 数据列表
     */
    @GetExchange("/list")
    @Operation(summary = "查询文件库列表", description = "根据查询条件返回文件库列表")
    Result<List<FileObjectVo>> selectList(FileObjectSelectDto selectDto);

    /**
     * 根据条件分页查询
     *
     * @param selectDto 查询条件DTO（包含分页参数）
     * @return 分页数据
     */
    @GetExchange("/page")
    @Operation(summary = "分页查询文件库列表", description = "分页查询文件库列表")
    Result<PageData<FileObjectVo>> selectPage(PageSelectListDto<FileObjectSelectDto> selectDto);

    /**
     * 直接上传小文件。
     *
     * @param file       文件
     * @param source     来源
     * @param publicFlag 公开标识
     * @param organId    超管代传机构
     * @param storageId  租户存储 ID；不传则写入工作区
     * @return 文件 VO
     */
    @PostExchange(value = "/upload", contentType = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "上传文件", description = "直接上传小文件")
    Result<FileObjectVo> upload(@RequestPart("file") MultipartFile file,
                                @RequestParam(value = "source", required = false) String source,
                                @RequestParam(value = "publicFlag", required = false) Byte publicFlag,
                                @RequestParam(value = "organId", required = false) Long organId,
                                @RequestParam(value = "storageId", required = false) Long storageId);

    /**
     * 按 ID 批量查询。
     *
     * @param ids 主键列表
     * @return 文件 VO 列表
     */
    @PostExchange("/by_ids")
    @Operation(summary = "按 ID 批量查询文件", description = "超过批量上限时报参数错误")
    Result<List<FileObjectVo>> selectByIds(@RequestBody List<Long> ids);

    /**
     * 签发授权链接。
     *
     * @param id 文件 ID
     * @return 授权 URL
     */
    @PostExchange("/{id}/link")
    @Operation(summary = "签发授权链接", description = "返回带签名与过期时间的授权地址")
    Result<String> link(@Parameter(description = "文件标识") @PathVariable Long id);

    /**
     * 设为公开。
     *
     * @param id 文件 ID
     * @return 公开 URL
     */
    @PostExchange("/{id}/publish")
    @Operation(summary = "公开文件", description = "设为公开并返回公开地址")
    Result<String> publish(@Parameter(description = "文件标识") @PathVariable Long id);

    /**
     * 取消公开。
     *
     * @param id 文件 ID
     * @return 影响行数
     */
    @PostExchange("/{id}/unpublish")
    @Operation(summary = "取消公开", description = "取消文件公开访问")
    Result<Integer> unpublish(@Parameter(description = "文件标识") @PathVariable Long id);

    /**
     * 改名。
     *
     * @param id   文件 ID
     * @param body 含 name 字段
     * @return 影响行数
     */
    @PostExchange("/{id}/rename")
    @Operation(summary = "改名", description = "只改文件名")
    Result<Integer> rename(@Parameter(description = "文件标识") @PathVariable Long id,
                           @RequestBody Map<String, String> body);

    /**
     * 删除文件。
     *
     * @param id 文件 ID
     * @return 影响行数
     */
    @DeleteExchange("/{id}")
    @Operation(summary = "删除文件库记录", description = "根据主键删除文件库记录，并删除存储内容")
    Result<Integer> delete(@Parameter(description = "文件库标识") @PathVariable Long id);

    /**
     * 按 ID 取内容。
     *
     * @param id 文件 ID
     * @return 文件流
     */
    @GetExchange("/{id}/content")
    @Operation(summary = "按 ID 取文件内容", description = "机构隔离，供服务间取内容")
    ResponseEntity<Resource> content(@Parameter(description = "文件标识") @PathVariable Long id);

    /**
     * 初始化分片上传。
     *
     * @param dto 初始化入参
     * @return 凭证与分片大小
     */
    @PostExchange("/multipart/initiate")
    @Operation(summary = "初始化分片上传", description = "返回上传凭证与分片大小")
    Result<FileUploadInitVo> initiateMultipart(@RequestBody @Validated FileUploadInitDto dto);

    /**
     * 上传分片。
     *
     * @param uploadToken 上传凭证
     * @param partNumber  分片号
     * @param file        分片内容
     * @return 影响行数
     */
    @PostExchange(value = "/multipart/part", contentType = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "上传分片", description = "分片号从 1 开始，同号重传覆盖")
    Result<Integer> uploadPart(@RequestParam("uploadToken") String uploadToken,
                               @RequestParam("partNumber") Integer partNumber,
                               @RequestPart("file") MultipartFile file);

    /**
     * 列举已传分片。
     *
     * @param uploadToken 上传凭证
     * @return 分片列表
     */
    @GetExchange("/multipart/parts")
    @Operation(summary = "列举已传分片", description = "用于断点续传")
    Result<List<FilePartVo>> listParts(@RequestParam("uploadToken") String uploadToken);

    /**
     * 完成分片上传。
     *
     * @param dto 完成入参
     * @return 文件 VO
     */
    @PostExchange("/multipart/complete")
    @Operation(summary = "完成分片上传", description = "合并分片、识别类型并落库")
    Result<FileObjectVo> completeMultipart(@RequestBody @Validated FileUploadCompleteDto dto);

    /**
     * 取消分片上传。
     *
     * @param uploadToken 上传凭证
     * @return 影响行数
     */
    @PostExchange("/multipart/abort")
    @Operation(summary = "取消分片上传", description = "删除已传分片")
    Result<Integer> abortMultipart(@RequestParam("uploadToken") String uploadToken);

    /**
     * 按地址导入到工作区。
     *
     * @param dto 导入入参
     * @return 文件 VO
     */
    @PostExchange("/import")
    @Operation(summary = "按地址导入", description = "流式下载后写入工作区（暂存）")
    Result<FileObjectVo> importFromUrl(@RequestBody @Validated FileImportDto dto);

    /**
     * 转存到租户存储。
     *
     * @param dto 转存入参
     * @return 每个文件的转存结果
     */
    @PostExchange("/transfer")
    @Operation(summary = "转存文件", description = "将暂存文件复制到目标租户存储并改为持久")
    Result<List<FileTransferVo>> transfer(@RequestBody @Validated FileTransferDto dto);
}
