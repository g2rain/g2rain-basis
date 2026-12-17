package com.g2rain.basis.converter;

import com.g2rain.common.converter.CommonConverter;
import com.g2rain.basis.dao.po.FileStoragePo;
import com.g2rain.basis.dto.FileStorageAddDto;
import com.g2rain.basis.dto.FileStorageDto;
import com.g2rain.basis.dto.FileStorageEditDto;
import com.g2rain.basis.vo.FileStorageVo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.time.LocalDateTime;

/**
 * 租户存储配置表转换器
 * 用于Po、Vo、Dto之间的相互转换
 * 表名: file_storage
 *
 * @author G2rain Generator
 */
@Mapper(uses = CommonConverter.class)
public interface FileStorageConverter {

    /**
     * 单例实例，通过 {@link Mappers#getMapper(Class)} 获取 MapStruct 自动生成的实现。
     */
    FileStorageConverter INSTANCE = Mappers.getMapper(FileStorageConverter.class);

    /**
     * Po -> Vo
     * 自动将 createTime 和 updateTime 从 {@link LocalDateTime} 转换为 {@link String}
     */
    @Mapping(target = "id", source = "id")
    @Mapping(target = "createTime", source = "createTime", qualifiedByName = "localDateTimeToString")
    @Mapping(target = "updateTime", source = "updateTime", qualifiedByName = "localDateTimeToString")
    FileStorageVo po2vo(FileStoragePo po);

    /**
     * Dto -> Po
     * 自动将 createTime 和 updateTime 从 {@link String} 转换为 {@link LocalDateTime}
     * 忽略 version 字段
     * 忽略 deleteFlag 字段
     */
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "deleteFlag", ignore = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "createTime", source = "createTime", qualifiedByName = "stringToLocalDateTime")
    @Mapping(target = "updateTime", source = "updateTime", qualifiedByName = "stringToLocalDateTime")
    FileStoragePo dto2po(FileStorageDto dto);

    /**
     * 新增入参转为统一保存 DTO。
     *
     * @param addDto 新增入参
     * @return 保存 DTO
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    FileStorageDto add2dto(FileStorageAddDto addDto);

    /**
     * 修改入参转为统一保存 DTO。
     *
     * @param editDto 修改入参
     * @return 保存 DTO
     */
    @Mapping(target = "id", source = "id")
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    FileStorageDto edit2dto(FileStorageEditDto editDto);
}
