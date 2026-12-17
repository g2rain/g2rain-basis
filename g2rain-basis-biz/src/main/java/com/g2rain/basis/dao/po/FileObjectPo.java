package com.g2rain.basis.dao.po;

import com.g2rain.common.model.BasePo;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


/**
 * 文件库返回Po
 * 关联表名: file_object
 * 功能：封装实体数据，继承BasePo复用基础字段逻辑
 *
 * @author G2rain Generator
 */
@Setter
@Getter
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class FileObjectPo extends BasePo {

    /**
     * 机构标识（租户机构）
     */
    private Long organId;

    /**
     * 上传或生成该文件的用户；系统产生时为空
     */
    private Long userId;

    /**
     * 访问标识（fo_ 前缀 + base62 随机串，不可枚举，区分大小写）
     */
    private String fileKey;

    /**
     * 文件名（含扩展名）
     */
    private String name;

    /**
     * 按内容识别的 MIME 类型
     */
    private String contentType;

    /**
     * 字节数
     */
    private Long size;

    /**
     * 内容摘要（十六进制）
     */
    private String sha256;

    /**
     * 租户存储ID（file_storage.id）；暂存文件为空，位于当前工作区
     */
    private Long storageId;

    /**
     * 存储内的相对路径
     */
    private String storagePath;

    /**
     * 保留方式[TRANSIENT:暂存（工作区，到期清理）, PERSISTENT:持久（租户存储）]
     */
    private String retention;

    /**
     * 公开标识[0:否, 1:是]；公开后可经公开地址免登录访问
     */
    private Byte publicFlag;

    /**
     * 来源[UPLOAD:上传, GENERATED:生成]
     */
    private String source;

    /**
     * 删除标识[0:未删除, 1:已删除]
     */
    private Boolean deleteFlag;
}