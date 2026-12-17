package com.g2rain.basis.service.impl;

import com.g2rain.basis.dao.FileObjectDao;
import com.g2rain.basis.dao.FileStorageDao;
import com.g2rain.basis.dao.po.FileStoragePo;
import com.g2rain.basis.dto.FileStorageDto;
import com.g2rain.basis.enums.BasisErrorCode;
import com.g2rain.basis.enums.OrganStatus;
import com.g2rain.basis.enums.StorageType;
import com.g2rain.common.exception.BusinessException;
import com.g2rain.common.exception.SystemErrorCode;
import com.g2rain.common.id.IdGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FileStorageServiceImplTest {

    private FileStorageServiceImpl service;

    private FileStorageDao fileStorageDao;

    private FileObjectDao fileObjectDao;

    @BeforeEach
    void setUp() {
        service = new FileStorageServiceImpl();
        fileStorageDao = mock(FileStorageDao.class);
        fileObjectDao = mock(FileObjectDao.class);
        IdGenerator idGenerator = mock(IdGenerator.class);
        when(idGenerator.generateId()).thenReturn(9001L);
        service.setIdGenerator(idGenerator);
        ReflectionTestUtils.setField(service, "fileStorageDao", fileStorageDao);
        ReflectionTestUtils.setField(service, "fileObjectDao", fileObjectDao);
    }

    @Test
    void save_shouldRejectInvalidLocalDir() {
        FileStorageDto dto = validDto();
        dto.setConfig("{\"dir\":\"../escape\"}");
        BusinessException ex = assertThrows(BusinessException.class, () -> service.save(dto));
        assertEquals(SystemErrorCode.PARAM_VAL_INVALID.code(), ex.getErrorCode());
        verify(fileStorageDao, never()).insert(any());
    }

    @Test
    void save_shouldAcceptValidLocalDir() {
        when(fileStorageDao.insert(any())).thenReturn(1);
        Long id = service.save(validDto());
        assertEquals(9001L, id);
        verify(fileStorageDao).insert(any());
    }

    @Test
    void delete_shouldRejectWhenReferenced() {
        FileStoragePo existing = new FileStoragePo();
        existing.setId(9001L);
        when(fileStorageDao.selectById(9001L)).thenReturn(existing);
        when(fileObjectDao.existsByStorageId(9001L)).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.delete(9001L));
        assertEquals(BasisErrorCode.FILE_STORAGE_IN_USE.code(), ex.getErrorCode());
        verify(fileStorageDao, never()).delete(9001L);
    }

    @Test
    void save_shouldRejectRealConfigChangeWhenReferenced() {
        FileStoragePo existing = existingPo();
        when(fileStorageDao.selectById(9001L)).thenReturn(existing);
        when(fileObjectDao.existsByStorageId(9001L)).thenReturn(true);

        FileStorageDto changeConfig = new FileStorageDto();
        changeConfig.setId(9001L);
        changeConfig.setConfig("{\"dir\":\"other\"}");
        BusinessException configEx = assertThrows(BusinessException.class, () -> service.save(changeConfig));
        assertEquals(BasisErrorCode.FILE_STORAGE_IN_USE.code(), configEx.getErrorCode());
        verify(fileStorageDao, never()).update(any());
    }

    @Test
    void save_shouldAllowSameTypeConfigWithNameChangeWhenReferenced() {
        FileStoragePo existing = existingPo();
        when(fileStorageDao.selectById(9001L)).thenReturn(existing);
        when(fileObjectDao.existsByStorageId(9001L)).thenReturn(true);
        when(fileStorageDao.update(any())).thenReturn(1);

        FileStorageDto sameValues = new FileStorageDto();
        sameValues.setId(9001L);
        sameValues.setName("renamed");
        sameValues.setType(StorageType.LOCAL.name());
        sameValues.setConfig("{ \"dir\" : \"docs\" }");
        assertEquals(9001L, service.save(sameValues));

        FileStorageDto changeStatus = new FileStorageDto();
        changeStatus.setId(9001L);
        changeStatus.setStatus(OrganStatus.INACTIVE.name());
        assertEquals(9001L, service.save(changeStatus));
        verify(fileStorageDao, times(2)).update(any());
    }

    private static FileStorageDto validDto() {
        FileStorageDto dto = new FileStorageDto();
        dto.setOrganId(1001L);
        dto.setName("docs");
        dto.setType(StorageType.LOCAL.name());
        dto.setStatus(OrganStatus.ACTIVE.name());
        dto.setConfig("{\"dir\":\"docs\"}");
        return dto;
    }

    private static FileStoragePo existingPo() {
        FileStoragePo existing = new FileStoragePo();
        existing.setId(9001L);
        existing.setOrganId(1001L);
        existing.setName("docs");
        existing.setType(StorageType.LOCAL.name());
        existing.setStatus(OrganStatus.ACTIVE.name());
        existing.setConfig("{\"dir\":\"docs\"}");
        return existing;
    }
}
