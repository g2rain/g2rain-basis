package com.g2rain.basis.storage;

import com.g2rain.basis.config.FileProperties;
import com.g2rain.basis.dao.FileStorageDao;
import com.g2rain.basis.dao.po.FileObjectPo;
import com.g2rain.basis.dao.po.FileStoragePo;
import com.g2rain.basis.enums.BasisErrorCode;
import com.g2rain.basis.enums.OrganStatus;
import com.g2rain.basis.enums.StorageType;
import com.g2rain.basis.storage.local.LocalFileStorage;
import com.g2rain.common.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StorageRegistryTest {

    @TempDir
    Path tempDir;

    private FileStorageDao fileStorageDao;

    private StorageRegistry registry;

    private FileStorage workspace;

    @BeforeEach
    void setUp() {
        fileStorageDao = mock(FileStorageDao.class);
        workspace = new LocalFileStorage(tempDir.resolve("workspace"));
        FileProperties.TenantCache cache = new FileProperties.TenantCache();
        cache.setMaxSize(10);
        registry = new StorageRegistry(Map.of("plain", workspace), "plain", fileStorageDao,
            tempDir.resolve("tenants").toString(), cache);
    }

    @Test
    void workspace_shouldReturnConfiguredInstance() {
        assertSame(workspace, registry.workspace());
    }

    @Test
    void multipart_shouldRejectNonMultipartStorage() {
        FileStorage plain = new StubFileStorage();
        StorageRegistry plainRegistry = new StorageRegistry(Map.of("plain", plain), "plain", fileStorageDao,
            tempDir.resolve("tenants").toString(), new FileProperties.TenantCache());
        BusinessException ex = assertThrows(BusinessException.class, () -> plainRegistry.multipart(plain));
        assertEquals(BasisErrorCode.FILE_MULTIPART_UNSUPPORTED.code(), ex.getErrorCode());
    }

    @Test
    void tenant_shouldRejectMissingOrInactive() {
        when(fileStorageDao.selectById(1L)).thenReturn(null);
        BusinessException missing = assertThrows(BusinessException.class, () -> registry.tenant(1L, 1001L));
        assertEquals(BasisErrorCode.FILE_STORAGE_UNAVAILABLE.code(), missing.getErrorCode());

        FileStoragePo inactive = storagePo(2L, 1001L, OrganStatus.INACTIVE.name(), 0);
        when(fileStorageDao.selectById(2L)).thenReturn(inactive);
        BusinessException stopped = assertThrows(BusinessException.class, () -> registry.tenant(2L, 1001L));
        assertEquals(BasisErrorCode.FILE_STORAGE_UNAVAILABLE.code(), stopped.getErrorCode());
    }

    @Test
    void tenant_shouldRejectOrganMismatch() {
        FileStoragePo other = storagePo(9L, 2002L, OrganStatus.ACTIVE.name(), 0);
        when(fileStorageDao.selectById(9L)).thenReturn(other);
        BusinessException cross = assertThrows(BusinessException.class, () -> registry.tenant(9L, 1001L));
        assertEquals(BasisErrorCode.FILE_STORAGE_UNAVAILABLE.code(), cross.getErrorCode());
    }

    @Test
    void of_shouldAllowInactiveButRejectOrganMismatch() {
        FileStoragePo inactive = storagePo(3L, 1001L, OrganStatus.INACTIVE.name(), 0);
        when(fileStorageDao.selectByIdWithoutIsolation(3L)).thenReturn(inactive);

        FileObjectPo sameOrgan = new FileObjectPo();
        sameOrgan.setOrganId(1001L);
        sameOrgan.setStorageId(3L);
        assertSame(registry.of(sameOrgan), registry.of(sameOrgan));

        FileObjectPo otherOrgan = new FileObjectPo();
        otherOrgan.setOrganId(2002L);
        otherOrgan.setStorageId(3L);
        BusinessException cross = assertThrows(BusinessException.class, () -> registry.of(otherOrgan));
        assertEquals(BasisErrorCode.FILE_STORAGE_UNAVAILABLE.code(), cross.getErrorCode());
    }

    @Test
    void tenant_shouldInvalidateCacheByVersion() {
        FileStoragePo v0 = storagePo(5L, 1001L, OrganStatus.ACTIVE.name(), 0);
        FileStoragePo v1 = storagePo(5L, 1001L, OrganStatus.ACTIVE.name(), 1);
        when(fileStorageDao.selectById(5L)).thenReturn(v0, v0, v1);

        FileStorage first = registry.tenant(5L, 1001L);
        FileStorage secondSameVersion = registry.tenant(5L, 1001L);
        assertSame(first, secondSameVersion);

        FileStorage afterBump = registry.tenant(5L, 1001L);
        assertNotSame(first, afterBump);
    }

    @Test
    void of_shouldUseWorkspaceWhenStorageIdNull() {
        FileObjectPo po = new FileObjectPo();
        po.setOrganId(1001L);
        assertSame(workspace, registry.of(po));
    }

    private static FileStoragePo storagePo(Long id, Long organId, String status, int version) {
        FileStoragePo po = new FileStoragePo();
        po.setId(id);
        po.setOrganId(organId);
        po.setType(StorageType.LOCAL.name());
        po.setStatus(status);
        po.setConfig("{\"dir\":\"docs\"}");
        po.setVersion(version);
        return po;
    }

    private static final class StubFileStorage implements FileStorage {

        @Override
        public void write(String path, InputStream content) {
            throw new UnsupportedOperationException();
        }

        @Override
        public InputStream open(String path) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void delete(String path) {
            throw new UnsupportedOperationException();
        }
    }
}
