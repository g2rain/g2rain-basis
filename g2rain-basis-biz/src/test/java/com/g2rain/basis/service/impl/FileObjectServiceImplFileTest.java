package com.g2rain.basis.service.impl;

import com.g2rain.basis.config.FileConfiguration;
import com.g2rain.basis.config.FileProperties;
import com.g2rain.basis.dao.FileObjectDao;
import com.g2rain.basis.dao.FileStorageDao;
import com.g2rain.basis.dao.po.FileObjectPo;
import com.g2rain.basis.dao.po.FileStoragePo;
import com.g2rain.basis.dto.FileImportDto;
import com.g2rain.basis.dto.FileObjectSelectDto;
import com.g2rain.basis.dto.FileTransferDto;
import com.g2rain.basis.dto.FileUploadCompleteDto;
import com.g2rain.basis.dto.FileUploadInitDto;
import com.g2rain.basis.enums.BasisErrorCode;
import com.g2rain.basis.enums.FileRetention;
import com.g2rain.basis.enums.OrganStatus;
import com.g2rain.basis.enums.StorageType;
import com.g2rain.basis.storage.StorageRegistry;
import com.g2rain.basis.vo.FileObjectVo;
import com.g2rain.basis.vo.FilePartVo;
import com.g2rain.basis.vo.FileTransferVo;
import com.g2rain.basis.vo.FileUploadInitVo;
import com.g2rain.common.exception.BusinessException;
import com.g2rain.common.id.IdGenerator;
import com.g2rain.common.web.PrincipalContext;
import com.g2rain.common.web.PrincipalContextHolder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.util.unit.DataSize;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FileObjectServiceImplFileTest {

    private static final Long ORGAN_ID = 1001L;

    private static final Long TENANT_STORAGE_ID = 5001L;

    private static final String PLATFORM = "local-main";

    private static final byte[] PNG_BYTES = Base64.getDecoder().decode(
        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==");

    @TempDir
    Path tempDir;

    private FileObjectServiceImpl service;

    private FileObjectDao fileObjectDao;

    private FileStorageDao fileStorageDao;

    private FileProperties fileProperties;

    @BeforeEach
    void setUp() {
        byte[] signKeyBytes = "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8);
        fileProperties = new FileProperties();
        fileProperties.setSignKey(Base64.getEncoder().encodeToString(signKeyBytes));
        fileProperties.setMaxSize(DataSize.ofMegabytes(10));
        fileProperties.getMultipart().setPartSize(DataSize.ofBytes(4));
        fileProperties.getMultipart().setMaxSize(DataSize.ofMegabytes(10));
        fileProperties.setTenantRoot(tempDir.resolve("tenants").toString());

        FileProperties.Local local = new FileProperties.Local();
        local.setPlatform(PLATFORM);
        local.setRoot(tempDir.resolve("workspace").toString());
        FileProperties.Storage storage = new FileProperties.Storage();
        storage.setWorkspace(PLATFORM);
        storage.setLocal(List.of(local));
        fileProperties.setStorage(storage);
        fileStorageDao = mock(FileStorageDao.class);
        StorageRegistry storageRegistry = FileConfiguration.buildRegistry(fileProperties, fileStorageDao);

        service = new FileObjectServiceImpl();
        fileObjectDao = mock(FileObjectDao.class);
        when(fileObjectDao.insert(any())).thenReturn(1);
        AtomicLong idSeq = new AtomicLong(10L);
        IdGenerator idGenerator = mock(IdGenerator.class);
        when(idGenerator.generateId()).thenAnswer(invocation -> idSeq.getAndIncrement());
        service.setIdGenerator(idGenerator);
        ReflectionTestUtils.setField(service, "fileObjectDao", fileObjectDao);
        ReflectionTestUtils.setField(service, "storageRegistry", storageRegistry);
        ReflectionTestUtils.setField(service, "fileProperties", fileProperties);
    }

    @Test
    void signedLink_shouldAcceptValidAndRejectExpiredTamperedWrongKey() {
        String fileKey = "fo_abcdefghijklmnopqrstuvwxyz012345";
        long expires = Instant.now().getEpochSecond() + 3600;
        String sign = service.signLink(fileKey, expires);
        assertTrue(service.verifyLinkSign(fileKey, expires, sign));

        assertTrue(!service.verifyLinkSign(fileKey, Instant.now().getEpochSecond() - 1, sign));
        assertTrue(!service.verifyLinkSign(fileKey, expires, sign.substring(0, sign.length() - 1) + "x"));

        fileProperties.setSignKey(Base64.getEncoder().encodeToString("other-key-other-key-other-key!!".getBytes(StandardCharsets.UTF_8)));
        assertTrue(!service.verifyLinkSign(fileKey, expires, sign));
    }

    @Test
    void upload_shouldRejectTooLarge() {
        runAs(() -> {
            MockMultipartFile tooLarge = new MockMultipartFile("file", "big.png", "image/png",
                new byte[(int) fileProperties.getMaxSize().toBytes() + 1]);
            BusinessException large = assertThrows(BusinessException.class,
                () -> service.upload(tooLarge, null, null, null, null));
            assertEquals(BasisErrorCode.FILE_TOO_LARGE.code(), large.getErrorCode());
        });
    }

    @Test
    void upload_shouldWriteWorkspaceAsTransient() {
        runAs(() -> {
            MockMultipartFile file = new MockMultipartFile("file", "dot.png", "image/png", PNG_BYTES);
            FileObjectVo vo = service.upload(file, null, null, null, null);

            ArgumentCaptor<FileObjectPo> captor = ArgumentCaptor.forClass(FileObjectPo.class);
            verify(fileObjectDao).insert(captor.capture());
            FileObjectPo saved = captor.getValue();
            assertEquals("image/png", saved.getContentType());
            assertEquals((long) PNG_BYTES.length, saved.getSize());
            assertEquals(HexFormat.of().formatHex(sha256(PNG_BYTES)), saved.getSha256());
            assertNull(saved.getStorageId());
            assertEquals(FileRetention.TRANSIENT.name(), saved.getRetention());
            String today = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
            assertTrue(saved.getStoragePath().startsWith(ORGAN_ID + "/" + today + "/"));
            assertTrue(Files.exists(tempDir.resolve("workspace").resolve(saved.getStoragePath())));
            assertTrue(saved.getFileKey().matches("fo_[0-9A-Za-z]{32}"));
            assertEquals(saved.getFileKey(), vo.getFileKey());
        });
    }

    @Test
    void upload_shouldWriteTenantAsPersistent() {
        runAs(() -> {
            stubTenantStorage(TENANT_STORAGE_ID, ORGAN_ID, OrganStatus.ACTIVE.name());
            MockMultipartFile file = new MockMultipartFile("file", "dot.png", "image/png", PNG_BYTES);
            service.upload(file, null, null, null, TENANT_STORAGE_ID);

            ArgumentCaptor<FileObjectPo> captor = ArgumentCaptor.forClass(FileObjectPo.class);
            verify(fileObjectDao).insert(captor.capture());
            FileObjectPo saved = captor.getValue();
            assertEquals(TENANT_STORAGE_ID, saved.getStorageId());
            assertEquals(FileRetention.PERSISTENT.name(), saved.getRetention());
            assertTrue(Files.exists(tempDir.resolve("tenants").resolve(ORGAN_ID.toString())
                .resolve("docs").resolve(saved.getStoragePath())));
        });
    }

    @Test
    void upload_shouldRejectInactiveOrForeignTenantStorage() {
        runAs(() -> {
            stubTenantStorage(TENANT_STORAGE_ID, ORGAN_ID, OrganStatus.INACTIVE.name());
            MockMultipartFile file = new MockMultipartFile("file", "dot.png", "image/png", PNG_BYTES);
            BusinessException inactive = assertThrows(BusinessException.class,
                () -> service.upload(file, null, null, null, TENANT_STORAGE_ID));
            assertEquals(BasisErrorCode.FILE_STORAGE_UNAVAILABLE.code(), inactive.getErrorCode());

            stubTenantStorage(TENANT_STORAGE_ID, 9999L, OrganStatus.ACTIVE.name());
            BusinessException foreign = assertThrows(BusinessException.class,
                () -> service.upload(file, null, null, null, TENANT_STORAGE_ID));
            assertEquals(BasisErrorCode.FILE_STORAGE_UNAVAILABLE.code(), foreign.getErrorCode());

            when(fileStorageDao.selectById(TENANT_STORAGE_ID)).thenReturn(null);
            BusinessException missing = assertThrows(BusinessException.class,
                () -> service.upload(file, null, null, null, TENANT_STORAGE_ID));
            assertEquals(BasisErrorCode.FILE_STORAGE_UNAVAILABLE.code(), missing.getErrorCode());
        });
    }

    @Test
    void selectList_shouldFillExpireTimeForTransientOnly() {
        LocalDateTime createTime = LocalDateTime.of(2026, 1, 1, 12, 0);
        fileProperties.getWorkspace().setTtl(Duration.ofDays(30));

        FileObjectPo transientPo = new FileObjectPo();
        transientPo.setId(1L);
        transientPo.setRetention(FileRetention.TRANSIENT.name());
        transientPo.setCreateTime(createTime);

        FileObjectPo persistentPo = new FileObjectPo();
        persistentPo.setId(2L);
        persistentPo.setRetention(FileRetention.PERSISTENT.name());
        persistentPo.setStorageId(TENANT_STORAGE_ID);
        persistentPo.setCreateTime(createTime);

        when(fileObjectDao.selectList(any())).thenReturn(List.of(transientPo, persistentPo));

        List<FileObjectVo> vos = service.selectList(new FileObjectSelectDto());
        assertEquals(createTime.plusDays(30), vos.get(0).getExpireTime());
        assertNull(vos.get(1).getExpireTime());
    }

    @Test
    void uploadToken_shouldRoundTripAndRejectTamperExpireCrossOrgan() {
        runAs(() -> {
            FileObjectServiceImpl.UploadToken source = new FileObjectServiceImpl.UploadToken(
                ORGAN_ID, 2002L, "fo_abcdefghijklmnopqrstuvwxyz012345",
                ORGAN_ID + "/20261211/fo_abcdefghijklmnopqrstuvwxyz012345", null,
                "fo_abcdefghijklmnopqrstuvwxyz012345", Instant.now().getEpochSecond() + 3600,
                "a.txt", 8L);
            String token = service.issueUploadToken(source);
            FileObjectServiceImpl.UploadToken parsed = service.parseUploadToken(token);
            assertEquals(source.organId(), parsed.organId());
            assertEquals(source.userId(), parsed.userId());
            assertEquals(source.fileKey(), parsed.fileKey());
            assertEquals(source.storagePath(), parsed.storagePath());
            assertEquals(source.storageId(), parsed.storageId());
            assertEquals(source.uploadId(), parsed.uploadId());
            assertEquals(source.expires(), parsed.expires());
            assertEquals(source.name(), parsed.name());
            assertEquals(source.size(), parsed.size());

            int dot = token.indexOf('.');
            String payload = token.substring(0, dot);
            String sign = token.substring(dot + 1);
            assertThrows(BusinessException.class,
                () -> service.parseUploadToken(payload.substring(0, payload.length() - 1) + "A." + sign));
            assertThrows(BusinessException.class,
                () -> service.parseUploadToken(payload + "." + sign.substring(0, sign.length() - 1) + "x"));

            FileObjectServiceImpl.UploadToken expiredSource = new FileObjectServiceImpl.UploadToken(
                source.organId(), source.userId(), source.fileKey(), source.storagePath(), source.storageId(),
                source.uploadId(), Instant.now().getEpochSecond() - 10, source.name(), source.size());
            String expiredToken = service.issueUploadToken(expiredSource);
            BusinessException expired = assertThrows(BusinessException.class,
                () -> service.parseUploadToken(expiredToken));
            assertEquals(BasisErrorCode.FILE_UPLOAD_INVALID.code(), expired.getErrorCode());

            PrincipalContext other = PrincipalContext.of();
            other.setApplicationId(1L);
            other.setOrganId(9999L);
            other.setUserId(2L);
            other.setAdminCompany(false);
            PrincipalContextHolder.runWith(other, () -> {
                BusinessException cross = assertThrows(BusinessException.class,
                    () -> service.listParts(token));
                assertEquals(BasisErrorCode.FILE_UPLOAD_INVALID.code(), cross.getErrorCode());
            });
        });
    }

    @Test
    void multipart_shouldResumeAndMatchDirectUpload() {
        runAs(() -> {
            byte[] content = "abcdefghij".getBytes(StandardCharsets.UTF_8);
            FileUploadInitDto initDto = new FileUploadInitDto();
            initDto.setName("chunk.txt");
            initDto.setSize((long) content.length);
            FileUploadInitVo init = service.initiateMultipart(initDto);

            service.uploadPart(init.getUploadToken(), 1,
                new MockMultipartFile("file", "p1", "application/octet-stream", Arrays.copyOfRange(content, 0, 4)));
            List<FilePartVo> half = service.listParts(init.getUploadToken());
            assertEquals(1, half.size());
            assertEquals(1, half.getFirst().getPartNumber());

            service.uploadPart(init.getUploadToken(), 3,
                new MockMultipartFile("file", "p3", "application/octet-stream", Arrays.copyOfRange(content, 8, 10)));
            service.uploadPart(init.getUploadToken(), 2,
                new MockMultipartFile("file", "p2", "application/octet-stream", Arrays.copyOfRange(content, 4, 8)));

            FileUploadCompleteDto completeDto = new FileUploadCompleteDto();
            completeDto.setUploadToken(init.getUploadToken());
            FileObjectVo completed = service.completeMultipart(completeDto);

            ArgumentCaptor<FileObjectPo> captor = ArgumentCaptor.forClass(FileObjectPo.class);
            verify(fileObjectDao).insert(captor.capture());
            FileObjectPo saved = captor.getValue();
            assertEquals(content.length, saved.getSize().intValue());
            assertEquals(HexFormat.of().formatHex(sha256(content)), saved.getSha256());
            assertNull(saved.getStorageId());
            assertEquals(FileRetention.TRANSIENT.name(), saved.getRetention());
            assertEquals(completed.getSha256(), saved.getSha256());
            assertNotEquals("", saved.getContentType());
        });
    }

    @Test
    void multipart_shouldRejectInvalidPartAndIncomplete() {
        runAs(() -> {
            FileUploadInitDto initDto = new FileUploadInitDto();
            initDto.setName("a.txt");
            initDto.setSize(8L);
            FileUploadInitVo init = service.initiateMultipart(initDto);

            BusinessException outOfRange = assertThrows(BusinessException.class,
                () -> service.uploadPart(init.getUploadToken(), 99,
                    new MockMultipartFile("file", "p", "application/octet-stream", "abcd".getBytes(StandardCharsets.UTF_8))));
            assertEquals(BasisErrorCode.FILE_PART_INVALID.code(), outOfRange.getErrorCode());

            BusinessException tooBig = assertThrows(BusinessException.class,
                () -> service.uploadPart(init.getUploadToken(), 1,
                    new MockMultipartFile("file", "p", "application/octet-stream", "12345".getBytes(StandardCharsets.UTF_8))));
            assertEquals(BasisErrorCode.FILE_PART_INVALID.code(), tooBig.getErrorCode());

            service.uploadPart(init.getUploadToken(), 1,
                new MockMultipartFile("file", "p1", "application/octet-stream", "1234".getBytes(StandardCharsets.UTF_8)));
            FileUploadCompleteDto incomplete = new FileUploadCompleteDto();
            incomplete.setUploadToken(init.getUploadToken());
            BusinessException missing = assertThrows(BusinessException.class,
                () -> service.completeMultipart(incomplete));
            assertEquals(BasisErrorCode.FILE_PART_INVALID.code(), missing.getErrorCode());
        });
    }

    @Test
    void import_shouldRejectLoopbackPrivateMetadataAndNonHttp() {
        assertRejectedImportUrl("ftp://example.com/a.png");
        assertRejectedImportUrl("file:///tmp/a.png");
        assertRejectedImportUrl("http://127.0.0.1/a.png");
        assertRejectedImportUrl("http://localhost/a.png");
        assertRejectedImportUrl("http://10.0.0.1/a.png");
        assertRejectedImportUrl("http://192.168.1.1/a.png");
        assertRejectedImportUrl("http://172.16.5.1/a.png");
        assertRejectedImportUrl("http://169.254.169.254/latest/meta-data");
        assertRejectedImportUrl("http://metadata.google.internal/computeMetadata/v1/");
        assertRejectedImportUrl("http://[::1]/a.png");
    }

    @Test
    void import_shouldRejectRedirectToPrivate() {
        runAs(() -> {
            AtomicInteger hops = new AtomicInteger();
            service.setImportHttp(uri -> {
                if (hops.getAndIncrement() == 0) {
                    return new FileObjectServiceImpl.ImportHttpResult(302, "http://127.0.0.1/secret", null, null);
                }
                throw new AssertionError("should not follow private redirect");
            });
            FileImportDto dto = new FileImportDto();
            dto.setUrl("http://1.1.1.1/a.png");
            dto.setName("a.png");
            BusinessException rejected = assertThrows(BusinessException.class, () -> service.importFromUrl(dto));
            assertEquals(BasisErrorCode.FILE_IMPORT_REJECTED.code(), rejected.getErrorCode());
        });
    }

    @Test
    void import_shouldPersistTransientWithMockHttp() {
        runAs(() -> {
            service.setImportHttp(uri -> new FileObjectServiceImpl.ImportHttpResult(
                200, null, (long) PNG_BYTES.length, new ByteArrayInputStream(PNG_BYTES)));
            FileImportDto dto = new FileImportDto();
            dto.setUrl("http://1.1.1.1/dot.png");
            dto.setName("dot.png");
            dto.setSource("GENERATED");
            FileObjectVo vo = service.importFromUrl(dto);

            ArgumentCaptor<FileObjectPo> captor = ArgumentCaptor.forClass(FileObjectPo.class);
            verify(fileObjectDao).insert(captor.capture());
            FileObjectPo saved = captor.getValue();
            assertEquals(FileRetention.TRANSIENT.name(), saved.getRetention());
            assertNull(saved.getStorageId());
            assertEquals("GENERATED", saved.getSource());
            assertEquals(HexFormat.of().formatHex(sha256(PNG_BYTES)), saved.getSha256());
            assertEquals(saved.getFileKey(), vo.getFileKey());
            assertTrue(Files.exists(tempDir.resolve("workspace").resolve(saved.getStoragePath())));
        });
    }

    @Test
    void transfer_shouldBeIdempotentAndKeepIds() {
        runAs(() -> {
            stubTenantStorage(TENANT_STORAGE_ID, ORGAN_ID, OrganStatus.ACTIVE.name());
            MockMultipartFile file = new MockMultipartFile("file", "dot.png", "image/png", PNG_BYTES);
            FileObjectVo uploaded = service.upload(file, null, null, null, null);
            ArgumentCaptor<FileObjectPo> insertCaptor = ArgumentCaptor.forClass(FileObjectPo.class);
            verify(fileObjectDao).insert(insertCaptor.capture());
            FileObjectPo transientPo = insertCaptor.getValue();
            String workspacePath = transientPo.getStoragePath();
            Path workspaceFile = tempDir.resolve("workspace").resolve(workspacePath);

            when(fileObjectDao.selectById(transientPo.getId())).thenReturn(copyPo(transientPo));
            when(fileObjectDao.update(any())).thenAnswer(invocation -> {
                FileObjectPo update = invocation.getArgument(0);
                if (update.getStorageId() != null) {
                    transientPo.setStorageId(update.getStorageId());
                }
                if (update.getStoragePath() != null) {
                    transientPo.setStoragePath(update.getStoragePath());
                }
                if (update.getRetention() != null) {
                    transientPo.setRetention(update.getRetention());
                }
                return 1;
            });

            FileTransferDto dto = new FileTransferDto();
            dto.setFileIds(List.of(transientPo.getId()));
            dto.setStorageId(TENANT_STORAGE_ID);
            List<FileTransferVo> first = service.transfer(dto);
            assertEquals(1, first.size());
            assertTrue(first.getFirst().getTransferred());
            assertEquals(FileRetention.PERSISTENT.name(), transientPo.getRetention());
            assertEquals(TENANT_STORAGE_ID, transientPo.getStorageId());
            assertEquals(uploaded.getFileKey(), transientPo.getFileKey());
            assertEquals(uploaded.getId(), first.getFirst().getFileId());
            assertTrue(Files.exists(tempDir.resolve("tenants").resolve(ORGAN_ID.toString())
                .resolve("docs").resolve(transientPo.getStoragePath())));
            assertFalse(Files.exists(workspaceFile));

            when(fileObjectDao.selectById(transientPo.getId())).thenReturn(copyPo(transientPo));
            List<FileTransferVo> second = service.transfer(dto);
            assertEquals(1, second.size());
            assertFalse(second.getFirst().getTransferred());
        });
    }

    @Test
    void transfer_missingId_shouldReturnNotTransferred() {
        runAs(() -> {
            when(fileObjectDao.selectById(999L)).thenReturn(null);
            FileTransferDto dto = new FileTransferDto();
            dto.setFileIds(List.of(999L));
            dto.setStorageId(TENANT_STORAGE_ID);
            stubTenantStorage(TENANT_STORAGE_ID, ORGAN_ID, OrganStatus.ACTIVE.name());
            List<FileTransferVo> results = service.transfer(dto);
            assertEquals(1, results.size());
            assertFalse(results.getFirst().getTransferred());
        });
    }

    @Test
    void cleanup_shouldOnlyDeleteExpiredTransient() {
        FileObjectPo expired = new FileObjectPo();
        expired.setId(71L);
        expired.setOrganId(ORGAN_ID);
        expired.setFileKey("fo_expired000000000000000000000001");
        expired.setStoragePath(ORGAN_ID + "/20260101/fo_expired000000000000000000000001");
        expired.setRetention(FileRetention.TRANSIENT.name());
        expired.setCreateTime(LocalDateTime.now().minus(Duration.ofDays(40)));

        Path workspaceFile = tempDir.resolve("workspace").resolve(expired.getStoragePath());
        try {
            Files.createDirectories(workspaceFile.getParent());
            Files.write(workspaceFile, PNG_BYTES);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }

        when(fileObjectDao.selectExpiredTransientWithoutIsolation(any(), eq(0L), anyInt()))
            .thenReturn(List.of(expired));
        when(fileObjectDao.selectExpiredTransientWithoutIsolation(any(), eq(71L), anyInt()))
            .thenReturn(List.of());
        when(fileObjectDao.deleteWithoutIsolation(71L)).thenReturn(1);

        service.cleanupExpiredTransient();

        verify(fileObjectDao).deleteWithoutIsolation(71L);
        assertFalse(Files.exists(workspaceFile));
        verify(fileObjectDao, never()).delete(eq(71L));
    }

    @Test
    void cleanup_shouldFinishWhenWholeBatchFails() {
        fileProperties.getCleanup().setBatchSize(2);
        FileObjectPo first = expiredPo(81L, "fo_expired000000000000000000000081");
        FileObjectPo second = expiredPo(82L, "fo_expired000000000000000000000082");
        when(fileObjectDao.selectExpiredTransientWithoutIsolation(any(), eq(0L), eq(2)))
            .thenReturn(List.of(first, second));
        when(fileObjectDao.selectExpiredTransientWithoutIsolation(any(), eq(82L), eq(2)))
            .thenReturn(List.of());
        when(fileObjectDao.deleteWithoutIsolation(anyLong()))
            .thenThrow(new RuntimeException("delete failed"));

        service.cleanupExpiredTransient();

        verify(fileObjectDao, times(1)).selectExpiredTransientWithoutIsolation(any(), eq(0L), eq(2));
        verify(fileObjectDao, times(1)).selectExpiredTransientWithoutIsolation(any(), eq(82L), eq(2));
    }

    @Test
    void import_shouldRejectOversizedWhileStreaming() {
        runAs(() -> {
            fileProperties.getImport().setMaxSize(DataSize.ofBytes(64));
            AtomicLong consumed = new AtomicLong();
            InputStream oversized = new InputStream() {
                private long remaining = 1_000_000L;

                @Override
                public int read() {
                    if (remaining <= 0) {
                        return -1;
                    }
                    remaining--;
                    consumed.incrementAndGet();
                    return 'x';
                }

                @Override
                public int read(byte[] buffer, int offset, int length) {
                    if (remaining <= 0) {
                        return -1;
                    }
                    int toRead = (int) Math.min(length, remaining);
                    for (int i = 0; i < toRead; i++) {
                        buffer[offset + i] = 'x';
                    }
                    remaining -= toRead;
                    consumed.addAndGet(toRead);
                    return toRead;
                }
            };
            service.setImportHttp(uri -> new FileObjectServiceImpl.ImportHttpResult(200, null, null, oversized));
            FileImportDto dto = new FileImportDto();
            dto.setUrl("http://1.1.1.1/big.bin");
            dto.setName("big.bin");
            BusinessException tooLarge = assertThrows(BusinessException.class, () -> service.importFromUrl(dto));
            assertEquals(BasisErrorCode.FILE_TOO_LARGE.code(), tooLarge.getErrorCode());
            assertTrue(consumed.get() < 1_000_000L);
            assertTrue(consumed.get() <= 64L + 8192L);
            verify(fileObjectDao, never()).insert(any());
        });
    }

    @Test
    void import_shouldAcceptContentExactlyAtMaxSize() {
        runAs(() -> {
            long maxBytes = 64L;
            fileProperties.getImport().setMaxSize(DataSize.ofBytes(maxBytes));
            byte[] exact = new byte[(int) maxBytes];
            Arrays.fill(exact, (byte) 'a');
            service.setImportHttp(uri -> new FileObjectServiceImpl.ImportHttpResult(
                200, null, maxBytes, new ByteArrayInputStream(exact)));
            FileImportDto dto = new FileImportDto();
            dto.setUrl("http://1.1.1.1/exact.bin");
            dto.setName("exact.bin");
            FileObjectVo vo = service.importFromUrl(dto);
            ArgumentCaptor<FileObjectPo> captor = ArgumentCaptor.forClass(FileObjectPo.class);
            verify(fileObjectDao).insert(captor.capture());
            assertEquals(maxBytes, captor.getValue().getSize().longValue());
            assertEquals(vo.getFileKey(), captor.getValue().getFileKey());
        });
    }

    @Test
    void import_shouldRejectContentOneByteOverMaxSize() {
        runAs(() -> {
            long maxBytes = 64L;
            fileProperties.getImport().setMaxSize(DataSize.ofBytes(maxBytes));
            byte[] overByOne = new byte[(int) maxBytes + 1];
            Arrays.fill(overByOne, (byte) 'b');
            service.setImportHttp(uri -> new FileObjectServiceImpl.ImportHttpResult(
                200, null, null, new ByteArrayInputStream(overByOne)));
            FileImportDto dto = new FileImportDto();
            dto.setUrl("http://1.1.1.1/over.bin");
            dto.setName("over.bin");
            BusinessException tooLarge = assertThrows(BusinessException.class, () -> service.importFromUrl(dto));
            assertEquals(BasisErrorCode.FILE_TOO_LARGE.code(), tooLarge.getErrorCode());
            verify(fileObjectDao, never()).insert(any());
        });
    }

    private static FileObjectPo expiredPo(Long id, String fileKey) {
        FileObjectPo expired = new FileObjectPo();
        expired.setId(id);
        expired.setOrganId(ORGAN_ID);
        expired.setFileKey(fileKey);
        expired.setStoragePath(ORGAN_ID + "/20260101/" + fileKey);
        expired.setRetention(FileRetention.TRANSIENT.name());
        expired.setCreateTime(LocalDateTime.now().minus(Duration.ofDays(40)));
        return expired;
    }

    private void assertRejectedImportUrl(String url) {
        runAs(() -> {
            FileImportDto dto = new FileImportDto();
            dto.setUrl(url);
            dto.setName("a.png");
            BusinessException rejected = assertThrows(BusinessException.class, () -> service.importFromUrl(dto));
            assertEquals(BasisErrorCode.FILE_IMPORT_REJECTED.code(), rejected.getErrorCode());
        });
    }

    private static FileObjectPo copyPo(FileObjectPo source) {
        FileObjectPo copy = new FileObjectPo();
        copy.setId(source.getId());
        copy.setOrganId(source.getOrganId());
        copy.setUserId(source.getUserId());
        copy.setFileKey(source.getFileKey());
        copy.setName(source.getName());
        copy.setContentType(source.getContentType());
        copy.setSize(source.getSize());
        copy.setSha256(source.getSha256());
        copy.setStorageId(source.getStorageId());
        copy.setStoragePath(source.getStoragePath());
        copy.setRetention(source.getRetention());
        copy.setPublicFlag(source.getPublicFlag());
        copy.setSource(source.getSource());
        return copy;
    }

    private void stubTenantStorage(Long storageId, Long organId, String status) {
        FileStoragePo po = new FileStoragePo();
        po.setId(storageId);
        po.setOrganId(organId);
        po.setType(StorageType.LOCAL.name());
        po.setStatus(status);
        po.setConfig("{\"dir\":\"docs\"}");
        po.setVersion(0);
        when(fileStorageDao.selectById(storageId)).thenReturn(po);
        when(fileStorageDao.selectByIdWithoutIsolation(storageId)).thenReturn(po);
    }

    private static void runAs(Runnable action) {
        PrincipalContext context = PrincipalContext.of();
        context.setApplicationId(1L);
        context.setOrganId(ORGAN_ID);
        context.setUserId(2002L);
        context.setAdminCompany(false);
        PrincipalContextHolder.runWith(context, action);
    }

    private static byte[] sha256(byte[] content) {
        try {
            return java.security.MessageDigest.getInstance("SHA-256").digest(content);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}
