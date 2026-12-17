package com.g2rain.basis.service;

import com.g2rain.basis.dto.FileImportDto;
import com.g2rain.basis.dto.FileObjectAddDto;
import com.g2rain.basis.dto.FileObjectDto;
import com.g2rain.basis.dto.FileObjectEditDto;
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
import org.jspecify.annotations.Nullable;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 文件库服务接口
 * 表名: file_object
 *
 * @author G2rain Generator
 */
public interface FileObjectService {

    /**
     * 根据条件查询列表
     *
     * @param selectDto 查询条件 DTO
     * @return VO 对象列表
     */
    List<FileObjectVo> selectList(FileObjectSelectDto selectDto);

    /**
     * 根据条件分页查询
     *
     * @param selectDto 查询条件DTO（包含分页参数）
     * @return 分页 VO 数据
     */
    PageData<FileObjectVo> selectPage(PageSelectListDto<FileObjectSelectDto> selectDto);

    /**
     * 新增或更新数据
     *
     * @param dto 数据传输对象
     * @return 操作结果（影响行数）
     */
    Long save(FileObjectDto dto);

    /**
     * 新增数据。
     *
     * @param addDto 新增入参
     * @return 新增记录的主键
     */
    Long add(FileObjectAddDto addDto);

    /**
     * 修改数据；只传要修改的字段，未传的字段不修改。
     *
     * @param editDto 修改入参
     * @return 修改记录的主键
     */
    Long edit(FileObjectEditDto editDto);

    /**
     * 根据 ID 删除数据（先删记录，再删存储内容）。
     *
     * @param id 主键 ID
     * @return 操作结果（影响行数）
     */
    int delete(Long id);

    /**
     * 直接上传小文件。
     *
     * @param file       文件
     * @param source     来源，缺省 UPLOAD
     * @param publicFlag 公开标识，缺省 0
     * @param organId    超管代传时指定机构
     * @param storageId  租户存储 ID；不传则写入工作区
     * @return 文件 VO
     */
    FileObjectVo upload(MultipartFile file, @Nullable String source, @Nullable Byte publicFlag,
                        @Nullable Long organId, @Nullable Long storageId);

    /**
     * 按 ID 批量查询。
     *
     * @param ids 主键列表
     * @return 文件 VO 列表
     */
    List<FileObjectVo> selectByIds(List<Long> ids);

    /**
     * 签发授权链接。
     *
     * @param id 文件 ID
     * @return 授权 URL
     */
    String link(Long id);

    /**
     * 设为公开并返回公开地址。
     *
     * @param id 文件 ID
     * @return 公开 URL
     */
    String publish(Long id);

    /**
     * 取消公开。
     *
     * @param id 文件 ID
     * @return 影响行数
     */
    int unpublish(Long id);

    /**
     * 仅改文件名。
     *
     * @param id   文件 ID
     * @param name 新文件名
     * @return 影响行数
     */
    int rename(Long id, String name);

    /**
     * 按 ID 取内容（机构隔离）。
     *
     * @param id 文件 ID
     * @return 文件流响应
     */
    ResponseEntity<Resource> content(Long id);

    /**
     * 公开读（免登录，须已公开）。
     *
     * @param fileKey 访问标识
     * @return 文件流响应
     */
    ResponseEntity<Resource> openPublic(String fileKey);

    /**
     * 授权读（校验签名与过期）。
     *
     * @param fileKey 访问标识
     * @param expires 过期时间（秒）
     * @param sign    签名
     * @return 文件流响应
     */
    ResponseEntity<Resource> openSigned(String fileKey, long expires, String sign);

    /**
     * 初始化分片上传。
     *
     * @param dto 初始化入参
     * @return 凭证与分片大小
     */
    FileUploadInitVo initiateMultipart(FileUploadInitDto dto);

    /**
     * 上传一个分片。
     *
     * @param uploadToken 上传凭证
     * @param partNumber  分片号
     * @param file        分片内容
     * @return 影响行数（固定 1）
     */
    int uploadPart(String uploadToken, int partNumber, MultipartFile file);

    /**
     * 列举已传分片。
     *
     * @param uploadToken 上传凭证
     * @return 分片列表
     */
    List<FilePartVo> listParts(String uploadToken);

    /**
     * 完成分片上传并落库。
     *
     * @param dto 完成入参
     * @return 文件 VO
     */
    FileObjectVo completeMultipart(FileUploadCompleteDto dto);

    /**
     * 取消分片上传。
     *
     * @param uploadToken 上传凭证
     * @return 影响行数（固定 1）
     */
    int abortMultipart(String uploadToken);

    /**
     * 按地址导入到工作区（暂存）。
     *
     * @param dto 导入入参
     * @return 文件 VO
     */
    FileObjectVo importFromUrl(FileImportDto dto);

    /**
     * 将暂存文件转存到租户存储。
     *
     * @param dto 转存入参
     * @return 每个文件的转存结果
     */
    List<FileTransferVo> transfer(FileTransferDto dto);

    /**
     * 清理过期暂存文件（存储对象 + 逻辑删除记录）。
     */
    void cleanupExpiredTransient();
}
