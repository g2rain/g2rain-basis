package com.g2rain.basis.service.impl;

import com.g2rain.basis.converter.FileStorageConverter;
import com.g2rain.basis.dao.FileObjectDao;
import com.g2rain.basis.dao.FileStorageDao;
import com.g2rain.basis.dao.po.FileStoragePo;
import com.g2rain.basis.dto.FileStorageAddDto;
import com.g2rain.basis.dto.FileStorageDto;
import com.g2rain.basis.dto.FileStorageEditDto;
import com.g2rain.basis.dto.FileStorageSelectDto;
import com.g2rain.basis.enums.BasisErrorCode;
import com.g2rain.basis.enums.StorageType;
import com.g2rain.basis.service.FileStorageService;
import com.g2rain.basis.storage.StorageRegistry;
import com.g2rain.basis.vo.FileStorageVo;
import com.g2rain.common.exception.BusinessException;
import com.g2rain.common.exception.SystemErrorCode;
import com.g2rain.common.id.IdGenerator;
import com.g2rain.common.json.JsonCodec;
import com.g2rain.common.json.JsonCodecFactory;
import com.g2rain.common.model.PageData;
import com.g2rain.common.model.PageSelectListDto;
import com.g2rain.common.utils.Asserts;
import com.g2rain.common.utils.Moments;
import com.g2rain.common.utils.Strings;
import com.g2rain.common.validation.Validations;
import com.g2rain.mybatis.pagination.PageContext;
import com.g2rain.mybatis.pagination.model.Page;
import jakarta.annotation.Resource;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * 租户存储配置表服务实现类
 * 表名: file_storage
 *
 * @author G2rain Generator
 */
@Service(value = "fileStorageServiceImpl")
public class FileStorageServiceImpl implements FileStorageService {

    private static final JsonCodec JSON = JsonCodecFactory.instance();

    private static final Pattern LOCAL_DIR = Pattern.compile("^[A-Za-z0-9_-]{1,64}$");

    @Resource(name = "fileStorageDao")
    private FileStorageDao fileStorageDao;

    @Resource(name = "fileObjectDao")
    private FileObjectDao fileObjectDao;

    private IdGenerator idGenerator;

    @Qualifier("idGenerator")
    @Autowired(required = false)
    public void setIdGenerator(IdGenerator idGenerator) {
        this.idGenerator = idGenerator;
    }

    @Override
    public List<FileStorageVo> selectList(FileStorageSelectDto selectDto) {
        return fileStorageDao.selectList(selectDto)
            .stream()
            .map(FileStorageConverter.INSTANCE::po2vo)
            .toList();
    }

    @Override
    public PageData<FileStorageVo> selectPage(PageSelectListDto<FileStorageSelectDto> selectDto) {
        Page<FileStoragePo> page = PageContext.of(selectDto.getPageNum(), selectDto.getPageSize(), () ->
            fileStorageDao.selectList(selectDto.getQuery())
        );
        List<FileStorageVo> result = page.getResult()
            .stream()
            .map(FileStorageConverter.INSTANCE::po2vo)
            .toList();
        return PageData.of(page.getPageNum(), page.getPageSize(), page.getTotal(), result);
    }

    /**
     * 新增数据。
     *
     * @param addDto 新增入参
     * @return 新增记录的主键
     */
    @Override
    public Long add(FileStorageAddDto addDto) {
        return save(FileStorageConverter.INSTANCE.add2dto(addDto));
    }

    /**
     * 修改数据；只传要修改的字段，未传的字段不修改。
     *
     * @param editDto 修改入参
     * @return 修改记录的主键
     */
    @Override
    public Long edit(FileStorageEditDto editDto) {
        return save(FileStorageConverter.INSTANCE.edit2dto(editDto));
    }

    @Override
    public Long save(FileStorageDto dto) {
        Validations.validateSave(dto);

        // 转换 DTO 为 PO
        FileStoragePo entity = FileStorageConverter.INSTANCE.dto2po(dto);

        // 判断是新增还是更新
        Long id = entity.getId();
        if (Objects.isNull(id) || id == 0) {
            validateStorageConfig(dto.getType(), dto.getConfig());
            // 新增：使用IdGenerator生成主键
            entity.setId(idGenerator.generateId());
            LocalDateTime now = Moments.now();
            entity.setUpdateTime(now);
            entity.setCreateTime(now);
            int success = fileStorageDao.insert(entity);
            Asserts.greaterThan(success, 0, SystemErrorCode.CREATE_DATA_ERROR);
        } else {
            FileStoragePo existing = fileStorageDao.selectById(id);
            Asserts.isTrue(Objects.nonNull(existing), SystemErrorCode.DATA_NOT_EXISTS, id);
            String type = Strings.isNotBlank(dto.getType()) ? dto.getType() : existing.getType();
            String config = Strings.isNotBlank(dto.getConfig()) ? dto.getConfig() : existing.getConfig();
            if ((!Objects.equals(type, existing.getType()) || configChanged(config, existing.getConfig()))
                && fileObjectDao.existsByStorageId(id)) {
                throw new BusinessException(BasisErrorCode.FILE_STORAGE_IN_USE);
            }
            validateStorageConfig(type, config);
            // 更新：直接更新
            entity.setUpdateTime(Moments.now());
            int success = fileStorageDao.update(entity);
            Asserts.greaterThan(success, 0, SystemErrorCode.UPDATE_DATA_ERROR, id);
        }

        return entity.getId();
    }

    @Override
    public int delete(Long id) {
        FileStoragePo existing = fileStorageDao.selectById(id);
        Asserts.isTrue(Objects.nonNull(existing), SystemErrorCode.DATA_NOT_EXISTS, id);
        if (fileObjectDao.existsByStorageId(id)) {
            throw new BusinessException(BasisErrorCode.FILE_STORAGE_IN_USE);
        }
        return fileStorageDao.delete(id);
    }

    private static void validateStorageConfig(@Nullable String type, @Nullable String config) {
        if (Strings.isNotBlank(type)) {
            StorageType.validate(type);
        }
        if (StorageType.LOCAL.name().equals(type)) {
            validateLocalDir(config);
        }
    }

    private static boolean configChanged(@Nullable String config, @Nullable String existingConfig) {
        return !Objects.equals(JSON.str2map(config), JSON.str2map(existingConfig));
    }

    private static void validateLocalDir(@Nullable String config) {
        Map<String, Object> map = JSON.str2map(config);
        Object value = Objects.isNull(map) ? null : map.get(StorageRegistry.CONFIG_DIR);
        if (!(value instanceof String dir) || Strings.isBlank(dir) || !LOCAL_DIR.matcher(dir).matches()) {
            throw new BusinessException(SystemErrorCode.PARAM_VAL_INVALID, StorageRegistry.CONFIG_DIR);
        }
    }
}