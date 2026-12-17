package com.g2rain.basis.converter;

import com.g2rain.common.converter.CommonConverter;
import com.g2rain.basis.dao.po.FileObjectPo;
import com.g2rain.basis.dto.FileObjectAddDto;
import com.g2rain.basis.dto.FileObjectDto;
import com.g2rain.basis.dto.FileObjectEditDto;
import com.g2rain.basis.vo.FileObjectVo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.time.LocalDateTime;

/**
 * 文件库转换器
 * 用于Po、Vo、Dto之间的相互转换
 * 表名: file_object
 *
 * @author G2rain Generator
 */
@Mapper(uses = CommonConverter.class)
public interface FileObjectConverter {

    /**
     * 单例实例，通过 {@link Mappers#getMapper(Class)} 获取 MapStruct 自动生成的实现。
     */
    FileObjectConverter INSTANCE = Mappers.getMapper(FileObjectConverter.class);

    /**
     * Po -> Vo
     * 自动将 createTime 和 updateTime 从 {@link LocalDateTime} 转换为 {@link String}
     */
    @Mapping(target = "id", source = "id")
    @Mapping(target = "expireTime", ignore = true)
    @Mapping(target = "createTime", source = "createTime", qualifiedByName = "localDateTimeToString")
    @Mapping(target = "updateTime", source = "updateTime", qualifiedByName = "localDateTimeToString")
    FileObjectVo po2vo(FileObjectPo po);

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
    FileObjectPo dto2po(FileObjectDto dto);

    /**
     * 新增入参转为统一保存 DTO。
     *
     * @param addDto 新增入参
     * @return 保存 DTO
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    FileObjectDto add2dto(FileObjectAddDto addDto);

    /**
     * 修改入参转为统一保存 DTO。
     *
     * @param editDto 修改入参
     * @return 保存 DTO
     */
    @Mapping(target = "id", source = "id")
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    FileObjectDto edit2dto(FileObjectEditDto editDto);
}
