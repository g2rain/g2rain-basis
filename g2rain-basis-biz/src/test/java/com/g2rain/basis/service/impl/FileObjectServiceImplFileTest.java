package com.g2rain.basis.service.impl;

import com.g2rain.basis.config.FileConfiguration;
import com.g2rain.basis.config.FileProperties;
import com.g2rain.basis.dao.FileObjectDao;
import com.g2rain.basis.dao.po.FileObjectPo;
import com.g2rain.basis.dto.FileUploadCompleteDto;
import com.g2rain.basis.dto.FileUploadInitDto;
import com.g2rain.basis.enums.BasisErrorCode;
import com.g2rain.basis.storage.StorageRegistry;
import com.g2rain.basis.vo.FileObjectVo;
import com.g2rain.basis.vo.FilePartVo;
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

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FileObjectServiceImplFileTest {

    private static final Long ORGAN_ID = 1001L;

    private static final String PLATFORM = "local-main";

    private static final byte[] PNG_BYTES = Base64.getDecoder().decode(
        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==");

    @TempDir
    Path tempDir;

    private FileObjectServiceImpl service;

    private FileObjectDao fileObjectDao;

    private FileProperties fileProperties;

    @BeforeEach
    void setUp() {
        byte[] signKeyBytes = "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8);
        fileProperties = new FileProperties();
        fileProperties.setSignKey(Base64.getEncoder().encodeToString(signKeyBytes));
        fileProperties.setMaxSize(DataSize.ofMegabytes(10));
        fileProperties.getMultipart().setPartSize(DataSize.ofBytes(4));
        fileProperties.getMultipart().setMaxSize(DataSize.ofMegabytes(10));

        FileProperties.Local local = new FileProperties.Local();
        local.setPlatform(PLATFORM);
        local.setRoot(tempDir.toString());
        FileProperties.Storage storage = new FileProperties.Storage();
        storage.setDefaultPlatform(PLATFORM);
        storage.setLocal(List.of(local));
        StorageRegistry storageRegistry = FileConfiguration.buildRegistry(storage);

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
                () -> service.upload(tooLarge, null, null, null));
            assertEquals(BasisErrorCode.FILE_TOO_LARGE.code(), large.getErrorCode());
        });
    }

    @Test
    void upload_shouldPersistTypeSizeSha256AndDatePath() {
        runAs(() -> {
            MockMultipartFile file = new MockMultipartFile("file", "dot.png", "image/png", PNG_BYTES);
            FileObjectVo vo = service.upload(file, null, null, null);

            ArgumentCaptor<FileObjectPo> captor = ArgumentCaptor.forClass(FileObjectPo.class);
            verify(fileObjectDao).insert(captor.capture());
            FileObjectPo saved = captor.getValue();
            assertEquals("image/png", saved.getContentType());
            assertEquals((long) PNG_BYTES.length, saved.getSize());
            assertEquals(HexFormat.of().formatHex(sha256(PNG_BYTES)), saved.getSha256());
            assertEquals(PLATFORM, saved.getStorage());
            String today = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
            assertTrue(saved.getStoragePath().startsWith(ORGAN_ID + "/" + today + "/"));
            assertTrue(saved.getFileKey().matches("fo_[0-9A-Za-z]{32}"));
            assertEquals(saved.getFileKey(), vo.getFileKey());
        });
    }

    @Test
    void uploadToken_shouldRoundTripAndRejectTamperExpireCrossOrgan() {
        runAs(() -> {
            FileObjectServiceImpl.UploadToken source = new FileObjectServiceImpl.UploadToken(
                ORGAN_ID, 2002L, "fo_abcdefghijklmnopqrstuvwxyz012345",
                ORGAN_ID + "/20261211/fo_abcdefghijklmnopqrstuvwxyz012345", PLATFORM,
                "fo_abcdefghijklmnopqrstuvwxyz012345", Instant.now().getEpochSecond() + 3600,
                "a.txt", 8L);
            String token = service.issueUploadToken(source);
            FileObjectServiceImpl.UploadToken parsed = service.parseUploadToken(token);
            assertEquals(source.organId(), parsed.organId());
            assertEquals(source.userId(), parsed.userId());
            assertEquals(source.fileKey(), parsed.fileKey());
            assertEquals(source.storagePath(), parsed.storagePath());
            assertEquals(source.storage(), parsed.storage());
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
                source.organId(), source.userId(), source.fileKey(), source.storagePath(), source.storage(),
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
            assertEquals(PLATFORM, saved.getStorage());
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
