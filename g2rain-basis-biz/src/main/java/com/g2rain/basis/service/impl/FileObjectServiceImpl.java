package com.g2rain.basis.service.impl;

import com.g2rain.basis.config.FileProperties;
import com.g2rain.basis.converter.FileObjectConverter;
import com.g2rain.basis.dao.FileObjectDao;
import com.g2rain.basis.dao.po.FileObjectPo;
import com.g2rain.basis.dto.FileImportDto;
import com.g2rain.basis.dto.FileObjectAddDto;
import com.g2rain.basis.dto.FileObjectDto;
import com.g2rain.basis.dto.FileObjectEditDto;
import com.g2rain.basis.dto.FileObjectSelectDto;
import com.g2rain.basis.dto.FileTransferDto;
import com.g2rain.basis.dto.FileUploadCompleteDto;
import com.g2rain.basis.dto.FileUploadInitDto;
import com.g2rain.basis.enums.BasisErrorCode;
import com.g2rain.basis.enums.FileRetention;
import com.g2rain.basis.enums.FileSource;
import com.g2rain.basis.service.FileObjectService;
import com.g2rain.basis.storage.FileStorage;
import com.g2rain.basis.storage.MultipartStorage;
import com.g2rain.basis.storage.StoragePart;
import com.g2rain.basis.storage.StorageRegistry;
import com.g2rain.basis.utils.BasisUtils;
import com.g2rain.basis.vo.FileObjectVo;
import com.g2rain.basis.vo.FilePartVo;
import com.g2rain.basis.vo.FileTransferVo;
import com.g2rain.basis.vo.FileUploadInitVo;
import com.g2rain.common.exception.BusinessException;
import com.g2rain.common.exception.SystemErrorCode;
import com.g2rain.common.id.IdGenerator;
import com.g2rain.common.json.JsonCodec;
import com.g2rain.common.json.JsonCodecFactory;
import com.g2rain.common.model.PageData;
import com.g2rain.common.model.PageSelectListDto;
import com.g2rain.common.utils.Asserts;
import com.g2rain.common.utils.Collections;
import com.g2rain.common.utils.Moments;
import com.g2rain.common.utils.Strings;
import com.g2rain.common.validation.Validations;
import com.g2rain.common.web.PrincipalContextHolder;
import com.g2rain.mybatis.pagination.PageContext;
import com.g2rain.mybatis.pagination.model.Page;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.input.BoundedInputStream;
import org.apache.tika.Tika;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.DigestInputStream;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/**
 * 文件库服务实现类
 * 表名: file_object
 *
 * @author G2rain Generator
 */
@Slf4j
@Service(value = "fileObjectServiceImpl")
public class FileObjectServiceImpl implements FileObjectService {

    private static final String FILE_KEY_PREFIX = "fo_";

    private static final int FILE_KEY_LENGTH = 32;

    private static final DateTimeFormatter PATH_DATE = DateTimeFormatter.BASIC_ISO_DATE;

    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private static final String SHA_256 = "SHA-256";

    private static final String HEADER_X_CONTENT_TYPE_OPTIONS = "X-Content-Type-Options";

    private static final Base64.Encoder BASE64_URL_ENCODER = Base64.getUrlEncoder().withoutPadding();

    private static final Base64.Decoder BASE64_URL_DECODER = Base64.getUrlDecoder();

    private static final Base64.Decoder BASE64_DECODER = Base64.getDecoder();

    private static final Tika TIKA = new Tika();

    private static final JsonCodec JSON = JsonCodecFactory.instance();

    private static final byte PUBLIC_YES = 1;

    private static final byte PUBLIC_NO = 0;

    private static final String SCHEME_HTTP = "http";

    private static final String SCHEME_HTTPS = "https";

    private static final Set<String> BLOCKED_HOSTS = Set.of(
        "metadata.google.internal",
        "metadata.goog"
    );

    @Resource(name = "fileObjectDao")
    private FileObjectDao fileObjectDao;

    @Resource
    private StorageRegistry storageRegistry;

    @Resource
    private FileProperties fileProperties;

    private IdGenerator idGenerator;

    /**
     * 导入 HTTP 客户端（只构建一次；响应体流式读取，不能按次关闭）。
     */
    private HttpClient importHttpClient;

    /**
     * 导入 HTTP 拉取；测试可替换，避免连外网。
     */
    private Function<URI, ImportHttpResult> importHttp = this::httpGet;

    @Qualifier("idGenerator")
    @Autowired(required = false)
    public void setIdGenerator(IdGenerator idGenerator) {
        this.idGenerator = idGenerator;
    }

    @PostConstruct
    void initImportHttpClient() {
        this.importHttpClient = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER)
            .connectTimeout(fileProperties.getImport().getConnectTimeout())
            .build();
    }

    @Override
    public List<FileObjectVo> selectList(FileObjectSelectDto selectDto) {
        return fileObjectDao.selectList(selectDto)
            .stream()
            .map(this::toVoWithExpireTime)
            .toList();
    }

    @Override
    public PageData<FileObjectVo> selectPage(PageSelectListDto<FileObjectSelectDto> selectDto) {
        Page<FileObjectPo> page = PageContext.of(selectDto.getPageNum(), selectDto.getPageSize(), () ->
            fileObjectDao.selectList(selectDto.getQuery())
        );
        List<FileObjectVo> result = page.getResult()
            .stream()
            .map(this::toVoWithExpireTime)
            .toList();
        return PageData.of(page.getPageNum(), page.getPageSize(), page.getTotal(), result);
    }

    /**
     * Po 转 Vo，并为暂存文件填入到期时间（createTime + workspace.ttl）。
     */
    private FileObjectVo toVoWithExpireTime(FileObjectPo po) {
        FileObjectVo vo = FileObjectConverter.INSTANCE.po2vo(po);
        if (FileRetention.TRANSIENT.name().equals(po.getRetention()) && Objects.nonNull(po.getCreateTime())) {
            vo.setExpireTime(po.getCreateTime().plus(fileProperties.getWorkspace().getTtl()));
        }
        return vo;
    }

    /**
     * 新增数据。
     *
     * @param addDto 新增入参
     * @return 新增记录的主键
     */
    @Override
    public Long add(FileObjectAddDto addDto) {
        return save(FileObjectConverter.INSTANCE.add2dto(addDto));
    }

    /**
     * 修改数据；只传要修改的字段，未传的字段不修改。
     *
     * @param editDto 修改入参
     * @return 修改记录的主键
     */
    @Override
    public Long edit(FileObjectEditDto editDto) {
        return save(FileObjectConverter.INSTANCE.edit2dto(editDto));
    }

    @Override
    public Long save(FileObjectDto dto) {
        Validations.validateSave(dto);

        // 转换 DTO 为 PO
        FileObjectPo entity = FileObjectConverter.INSTANCE.dto2po(dto);

        // 判断是新增还是更新
        Long id = entity.getId();
        if (Objects.isNull(id) || id == 0) {
            // 新增：使用IdGenerator生成主键
            entity.setId(idGenerator.generateId());
            LocalDateTime now = Moments.now();
            entity.setUpdateTime(now);
            entity.setCreateTime(now);
            int success = fileObjectDao.insert(entity);
            Asserts.greaterThan(success, 0, SystemErrorCode.CREATE_DATA_ERROR);
        } else {
            FileObjectPo existing = fileObjectDao.selectById(id);
            Asserts.isTrue(Objects.nonNull(existing), SystemErrorCode.DATA_NOT_EXISTS, id);
            // 更新：直接更新
            entity.setUpdateTime(Moments.now());
            int success = fileObjectDao.update(entity);
            Asserts.greaterThan(success, 0, SystemErrorCode.UPDATE_DATA_ERROR, id);
        }

        return entity.getId();
    }

    @Override
    public int delete(Long id) {
        FileObjectPo existing = fileObjectDao.selectById(id);
        Asserts.isTrue(Objects.nonNull(existing), SystemErrorCode.DATA_NOT_EXISTS, id);
        int rows = fileObjectDao.delete(id);
        try {
            storageOf(existing).delete(existing.getStoragePath());
        } catch (RuntimeException ex) {
            log.warn("failed to delete file content after record delete, id={}, path={}",
                id, existing.getStoragePath(), ex);
        }
        return rows;
    }

    @Override
    public FileObjectVo upload(MultipartFile file, @Nullable String source, @Nullable Byte publicFlag,
                               @Nullable Long organId, @Nullable Long storageId) {
        long size = file.getSize();
        DataSize maxSize = fileProperties.getMaxSize();
        if (size > maxSize.toBytes()) {
            throw new BusinessException(BasisErrorCode.FILE_TOO_LARGE, maxSize.toString());
        }
        String fileName = sanitizeFileName(file.getOriginalFilename());
        Long resolvedOrganId = resolveOrganId(organId);
        try (InputStream in = file.getInputStream()) {
            return writeNewFile(in, fileName, maxSize.toBytes(), maxSize.toString(), storageId, resolvedOrganId,
                resolveSource(source), resolvePublicFlag(publicFlag));
        } catch (IOException ex) {
            throw new BusinessException(BasisErrorCode.FILE_STORAGE_FAILED, ex, fileName);
        }
    }

    @Override
    public FileObjectVo importFromUrl(FileImportDto dto) {
        String fileName = sanitizeFileName(dto.getName());
        Long organId = resolveOrganId(null);
        DataSize maxSize = fileProperties.getImport().getMaxSize();
        try (InputStream body = downloadImport(dto.getUrl())) {
            return writeNewFile(body, fileName, maxSize.toBytes(), maxSize.toString(), null, organId,
                resolveSource(dto.getSource()), PUBLIC_NO);
        } catch (BusinessException ex) {
            throw ex;
        } catch (IOException | RuntimeException ex) {
            log.warn("file import failed, url={}", dto.getUrl(), ex);
            throw new BusinessException(BasisErrorCode.FILE_IMPORT_FAILED);
        }
    }

    @Override
    public List<FileTransferVo> transfer(FileTransferDto dto) {
        List<Long> fileIds = dto.getFileIds();
        Asserts.isTrue(fileIds.size() <= fileProperties.getMaxBatch(), SystemErrorCode.PARAM_EXCEEDS_RANGE,
            fileIds.size(), "1-" + fileProperties.getMaxBatch());
        Long storageId = dto.getStorageId();
        List<FileTransferVo> results = new ArrayList<>(fileIds.size());
        for (Long fileId : fileIds) {
            results.add(transferOne(fileId, storageId));
        }
        return results;
    }

    @Override
    public void cleanupExpiredTransient() {
        LocalDateTime cutoff = Moments.now().minus(fileProperties.getWorkspace().getTtl());
        int batchSize = fileProperties.getCleanup().getBatchSize();
        long afterId = 0L;
        while (true) {
            List<FileObjectPo> batch = fileObjectDao.selectExpiredTransientWithoutIsolation(cutoff, afterId, batchSize);
            if (Collections.isEmpty(batch)) {
                return;
            }
            for (FileObjectPo po : batch) {
                try {
                    storageRegistry.of(po).delete(po.getStoragePath());
                    fileObjectDao.deleteWithoutIsolation(po.getId());
                } catch (RuntimeException ex) {
                    log.warn("failed to cleanup transient file, id={}, path={}",
                        po.getId(), po.getStoragePath(), ex);
                }
            }
            afterId = batch.getLast().getId();
            if (batch.size() < batchSize) {
                return;
            }
        }
    }

    @Override
    public List<FileObjectVo> selectByIds(List<Long> ids) {
        Asserts.isTrue(Collections.isNotEmpty(ids), SystemErrorCode.PARAM_VAL_INVALID, "ids");
        Asserts.isTrue(ids.size() <= fileProperties.getMaxBatch(), SystemErrorCode.PARAM_EXCEEDS_RANGE,
            ids.size(), "1-" + fileProperties.getMaxBatch());
        FileObjectSelectDto selectDto = new FileObjectSelectDto();
        selectDto.setIds(new HashSet<>(ids));
        return selectList(selectDto);
    }

    @Override
    public String link(Long id) {
        FileObjectPo existing = requireById(id);
        long expires = Instant.now().getEpochSecond() + fileProperties.getLinkTtl().toSeconds();
        String sign = sign(existing.getFileKey() + "." + expires);
        return fileProperties.getBaseUrl() + "/file_object/signed/" + existing.getFileKey()
            + "?expires=" + expires + "&sign=" + sign;
    }

    @Override
    public String publish(Long id) {
        FileObjectPo existing = requireById(id);
        existing.setPublicFlag(PUBLIC_YES);
        existing.setUpdateTime(Moments.now());
        int success = fileObjectDao.update(existing);
        Asserts.greaterThan(success, 0, SystemErrorCode.UPDATE_DATA_ERROR, id);
        return fileProperties.getBaseUrl() + "/file_object/public/" + existing.getFileKey();
    }

    @Override
    public int unpublish(Long id) {
        FileObjectPo existing = requireById(id);
        existing.setPublicFlag(PUBLIC_NO);
        existing.setUpdateTime(Moments.now());
        int success = fileObjectDao.update(existing);
        Asserts.greaterThan(success, 0, SystemErrorCode.UPDATE_DATA_ERROR, id);
        return success;
    }

    @Override
    public int rename(Long id, String name) {
        Asserts.isTrue(Strings.isNotBlank(name), SystemErrorCode.PARAM_VAL_INVALID, "name");
        FileObjectPo existing = requireById(id);
        existing.setName(sanitizeFileName(name));
        existing.setUpdateTime(Moments.now());
        int success = fileObjectDao.update(existing);
        Asserts.greaterThan(success, 0, SystemErrorCode.UPDATE_DATA_ERROR, id);
        return success;
    }

    @Override
    public ResponseEntity<org.springframework.core.io.Resource> content(Long id) {
        FileObjectPo existing = requireById(id);
        return buildContentResponse(existing, false);
    }

    @Override
    public ResponseEntity<org.springframework.core.io.Resource> openPublic(String fileKey) {
        FileObjectPo existing = findByFileKeyWithoutIsolation(fileKey);
        if (Objects.isNull(existing) || !Objects.equals(existing.getPublicFlag(), PUBLIC_YES)) {
            throw new BusinessException(BasisErrorCode.FILE_NOT_FOUND);
        }
        return buildContentResponse(existing, true);
    }

    @Override
    public ResponseEntity<org.springframework.core.io.Resource> openSigned(String fileKey, long expires, String sign) {
        if (!verifyLinkSign(fileKey, expires, sign)) {
            throw new BusinessException(BasisErrorCode.FILE_LINK_INVALID);
        }
        FileObjectPo existing = findByFileKeyWithoutIsolation(fileKey);
        if (Objects.isNull(existing)) {
            throw new BusinessException(BasisErrorCode.FILE_NOT_FOUND);
        }
        return buildContentResponse(existing, false);
    }

    @Override
    public FileUploadInitVo initiateMultipart(FileUploadInitDto dto) {
        long size = dto.getSize();
        DataSize maxSize = fileProperties.getMultipart().getMaxSize();
        if (size > maxSize.toBytes()) {
            throw new BusinessException(BasisErrorCode.FILE_TOO_LARGE, maxSize.toString());
        }
        Long organId = resolveOrganId(dto.getOrganId());
        Long userId = PrincipalContextHolder.getUserId();
        String fileKey = BasisUtils.randomKey(FILE_KEY_PREFIX, FILE_KEY_LENGTH);
        String storagePath = buildStoragePath(organId, fileKey);
        Long storageId = dto.getStorageId();
        MultipartStorage storage = storageRegistry.multipart(resolveWriteStorage(storageId, organId));
        String uploadId = storage.initiateParts(storagePath);
        long expires = Instant.now().getEpochSecond() + fileProperties.getMultipart().getTtl().toSeconds();
        UploadToken token = new UploadToken(organId, userId, fileKey, storagePath, storageId,
            uploadId, expires, sanitizeFileName(dto.getName()), size);
        return new FileUploadInitVo(issueUploadToken(token), fileProperties.getMultipart().getPartSize().toBytes());
    }

    @Override
    public int uploadPart(String uploadToken, int partNumber, MultipartFile file) {
        UploadToken token = parseUploadToken(uploadToken);
        assertCurrentOrgan(token.organId());
        long partSizeLimit = fileProperties.getMultipart().getPartSize().toBytes();
        int maxPartNumber = maxPartNumber(token.size(), partSizeLimit);
        if (partNumber < 1 || partNumber > maxPartNumber) {
            log.warn("multipart part number invalid, partNumber={}, max={}", partNumber, maxPartNumber);
            throw new BusinessException(BasisErrorCode.FILE_PART_INVALID);
        }
        if (file.getSize() > partSizeLimit) {
            log.warn("multipart part too large, size={}, limit={}", file.getSize(), partSizeLimit);
            throw new BusinessException(BasisErrorCode.FILE_PART_INVALID);
        }
        MultipartStorage storage = storageRegistry.multipart(resolveWriteStorage(token.storageId(), token.organId()));
        try (InputStream in = file.getInputStream()) {
            storage.writePart(token.storagePath(), token.uploadId(), partNumber, in);
        } catch (IOException ex) {
            throw new BusinessException(BasisErrorCode.FILE_STORAGE_FAILED, ex, token.storagePath());
        }
        return 1;
    }

    @Override
    public List<FilePartVo> listParts(String uploadToken) {
        UploadToken token = parseUploadToken(uploadToken);
        assertCurrentOrgan(token.organId());
        MultipartStorage storage = storageRegistry.multipart(resolveWriteStorage(token.storageId(), token.organId()));
        List<StoragePart> parts = storage.listParts(token.storagePath(), token.uploadId());
        return parts.stream()
            .map(part -> new FilePartVo(part.partNumber(), part.size()))
            .toList();
    }

    @Override
    public FileObjectVo completeMultipart(FileUploadCompleteDto dto) {
        UploadToken token = parseUploadToken(dto.getUploadToken());
        assertCurrentOrgan(token.organId());
        MultipartStorage storage = storageRegistry.multipart(resolveWriteStorage(token.storageId(), token.organId()));
        List<StoragePart> parts = storage.listParts(token.storagePath(), token.uploadId());
        assertPartsComplete(parts, token.size(), fileProperties.getMultipart().getPartSize().toBytes());
        storage.completeParts(token.storagePath(), token.uploadId());
        String contentType;
        String sha256;
        try {
            try (InputStream in = storage.open(token.storagePath())) {
                contentType = TIKA.detect(in, token.name());
            }
            try (InputStream in = storage.open(token.storagePath())) {
                sha256 = digestHex(in);
            }
        } catch (IOException ex) {
            safeDelete(storage, token.storagePath());
            throw new BusinessException(BasisErrorCode.FILE_STORAGE_FAILED, ex, token.storagePath());
        }
        FileObjectPo entity = newFileObject(token.organId(), token.fileKey(), token.name(), contentType,
            token.size(), sha256, token.storageId(), token.storagePath(),
            resolvePublicFlag(dto.getPublicFlag()), resolveSource(dto.getSource()));
        entity.setUserId(token.userId());
        try {
            insertEntity(entity);
        } catch (RuntimeException ex) {
            safeDelete(storage, token.storagePath());
            throw ex;
        }
        return FileObjectConverter.INSTANCE.po2vo(entity);
    }

    @Override
    public int abortMultipart(String uploadToken) {
        UploadToken token = parseUploadToken(uploadToken);
        assertCurrentOrgan(token.organId());
        MultipartStorage storage = storageRegistry.multipart(resolveWriteStorage(token.storageId(), token.organId()));
        storage.abortParts(token.storagePath(), token.uploadId());
        return 1;
    }

    private ResponseEntity<org.springframework.core.io.Resource> buildContentResponse(FileObjectPo existing,
                                                                                      boolean publicCache) {
        FileStorage storage = storageOf(existing);
        InputStream stream = storage.open(existing.getStoragePath());
        InputStreamResource resource = new InputStreamResource(stream);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentLength(existing.getSize());
        headers.set(HttpHeaders.CONTENT_DISPOSITION, contentDisposition(existing).toString());
        headers.set(HttpHeaders.CACHE_CONTROL, publicCache
            ? "public, max-age=" + fileProperties.getPublicMaxAge().toSeconds()
            : "private, no-store");
        headers.set(HEADER_X_CONTENT_TYPE_OPTIONS, "nosniff");
        return ResponseEntity.ok()
            .headers(headers)
            .contentType(MediaType.parseMediaType(existing.getContentType()))
            .body(resource);
    }

    private ContentDisposition contentDisposition(FileObjectPo existing) {
        boolean inline = isInlineContentType(existing.getContentType());
        ContentDisposition.Builder builder = inline ? ContentDisposition.inline() : ContentDisposition.attachment();
        return builder.filename(existing.getName(), StandardCharsets.UTF_8).build();
    }

    private static boolean isInlineContentType(String contentType) {
        if (Strings.isBlank(contentType) || contentType.startsWith("image/svg")) {
            return false;
        }
        return contentType.startsWith("image/")
            || contentType.equals("application/pdf")
            || contentType.startsWith("audio/")
            || contentType.startsWith("video/");
    }

    private FileObjectPo requireById(Long id) {
        FileObjectPo existing = fileObjectDao.selectById(id);
        Asserts.isTrue(Objects.nonNull(existing), SystemErrorCode.DATA_NOT_EXISTS, id);
        return existing;
    }

    private FileStorage storageOf(FileObjectPo po) {
        return storageRegistry.of(po);
    }

    private FileStorage resolveWriteStorage(@Nullable Long storageId, Long organId) {
        if (Objects.isNull(storageId)) {
            return storageRegistry.workspace();
        }
        return storageRegistry.tenant(storageId, organId);
    }

    private @Nullable FileObjectPo findByFileKeyWithoutIsolation(String fileKey) {
        FileObjectSelectDto selectDto = new FileObjectSelectDto();
        selectDto.setFileKey(fileKey);
        List<FileObjectPo> list = fileObjectDao.selectListWithoutIsolation(selectDto);
        if (Collections.isEmpty(list)) {
            return null;
        }
        return list.getFirst();
    }

    private Long resolveOrganId(@Nullable Long organId) {
        if (!PrincipalContextHolder.isAdminCompany() && !PrincipalContextHolder.isBackEnd()) {
            return PrincipalContextHolder.getOrganId();
        }
        if (Objects.nonNull(organId)) {
            return organId;
        }
        Long current = PrincipalContextHolder.getOrganId();
        Asserts.isTrue(Objects.nonNull(current), SystemErrorCode.PARAM_VAL_INVALID, "organId");
        return current;
    }

    private static String resolveSource(@Nullable String source) {
        if (Strings.isBlank(source)) {
            return FileSource.UPLOAD.name();
        }
        FileSource.validate(source);
        return source;
    }

    private static byte resolvePublicFlag(@Nullable Byte publicFlag) {
        if (Objects.isNull(publicFlag)) {
            return PUBLIC_NO;
        }
        return publicFlag;
    }

    private static String sanitizeFileName(@Nullable String originalFilename) {
        String name = Strings.isBlank(originalFilename) ? "unnamed" : originalFilename;
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (slash >= 0 && slash < name.length() - 1) {
            name = name.substring(slash + 1);
        }
        if (name.length() > 255) {
            name = name.substring(0, 255);
        }
        return name;
    }

    private static String buildStoragePath(Long organId, String fileKey) {
        return organId + "/" + LocalDate.now().format(PATH_DATE) + "/" + fileKey;
    }

    private FileTransferVo transferOne(Long fileId, Long storageId) {
        FileObjectPo po = fileObjectDao.selectById(fileId);
        if (Objects.isNull(po)) {
            return new FileTransferVo(fileId, false);
        }
        if (FileRetention.PERSISTENT.name().equals(po.getRetention())) {
            return new FileTransferVo(fileId, false);
        }
        String oldPath = po.getStoragePath();
        FileStorage source = storageRegistry.of(po);
        FileStorage target = storageRegistry.tenant(storageId, po.getOrganId());
        String newPath = buildStoragePath(po.getOrganId(), po.getFileKey());
        target.copyFrom(source, oldPath, newPath);
        FileObjectPo update = new FileObjectPo();
        update.setId(po.getId());
        update.setStorageId(storageId);
        update.setStoragePath(newPath);
        update.setRetention(FileRetention.PERSISTENT.name());
        update.setUpdateTime(Moments.now());
        int success = fileObjectDao.update(update);
        Asserts.greaterThan(success, 0, SystemErrorCode.UPDATE_DATA_ERROR, fileId);
        try {
            source.delete(oldPath);
        } catch (RuntimeException ex) {
            log.warn("failed to delete workspace object after transfer, id={}, path={}", fileId, oldPath, ex);
        }
        return new FileTransferVo(fileId, true);
    }

    private FileObjectVo writeNewFile(InputStream content, String fileName, long maxBytes, String maxLabel,
                                      @Nullable Long storageId, Long organId, String source, byte publicFlag) {
        String fileKey = BasisUtils.randomKey(FILE_KEY_PREFIX, FILE_KEY_LENGTH);
        String storagePath = buildStoragePath(organId, fileKey);
        FileStorage storage = resolveWriteStorage(storageId, organId);
        BoundedInputStream limited;
        try {
            limited = BoundedInputStream.builder()
                .setInputStream(content)
                .setMaxCount(maxBytes + 1)
                .setOnMaxCount((_, _) -> {
                    throw new BusinessException(BasisErrorCode.FILE_TOO_LARGE, maxLabel);
                })
                .get();
        } catch (IOException ex) {
            throw new BusinessException(BasisErrorCode.FILE_STORAGE_FAILED, ex, storagePath);
        }
        String sha256;
        try {
            sha256 = writeWithDigest(storage, storagePath, limited);
        } catch (RuntimeException ex) {
            safeDelete(storage, storagePath);
            throw ex;
        }
        long size = limited.getCount();
        String contentType;
        try (InputStream in = storage.open(storagePath)) {
            contentType = TIKA.detect(in, fileName);
        } catch (IOException ex) {
            safeDelete(storage, storagePath);
            throw new BusinessException(BasisErrorCode.FILE_STORAGE_FAILED, ex, storagePath);
        }
        FileObjectPo entity = newFileObject(organId, fileKey, fileName, contentType,
            size, sha256, storageId, storagePath, publicFlag, source);
        try {
            insertEntity(entity);
        } catch (RuntimeException ex) {
            safeDelete(storage, storagePath);
            throw ex;
        }
        return FileObjectConverter.INSTANCE.po2vo(entity);
    }

    private String writeWithDigest(FileStorage storage, String storagePath, InputStream content) {
        try {
            MessageDigest digest = MessageDigest.getInstance(SHA_256);
            DigestInputStream digestStream = new DigestInputStream(content, digest);
            storage.write(storagePath, digestStream);
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException ex) {
            throw new BusinessException(SystemErrorCode.SYSTEM_INTERNAL_ERROR, ex.getMessage());
        } catch (BusinessException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new BusinessException(BasisErrorCode.FILE_STORAGE_FAILED, ex, storagePath);
        }
    }

    private InputStream downloadImport(String url) {
        URI current;
        try {
            current = URI.create(url);
        } catch (IllegalArgumentException ex) {
            log.warn("file import rejected, invalid url={}", url);
            throw new BusinessException(BasisErrorCode.FILE_IMPORT_REJECTED);
        }
        int maxRedirects = fileProperties.getImport().getMaxRedirects();
        long maxBytes = fileProperties.getImport().getMaxSize().toBytes();
        for (int hop = 0; hop <= maxRedirects; hop++) {
            validateImportUri(current);
            ImportHttpResult response;
            try {
                response = importHttp.apply(current);
            } catch (BusinessException ex) {
                throw ex;
            } catch (RuntimeException ex) {
                log.warn("file import failed, url={}", current, ex);
                throw new BusinessException(BasisErrorCode.FILE_IMPORT_FAILED);
            }
            int status = response.status();
            if (status >= 300 && status < 400) {
                String location = response.location();
                closeQuietly(response.body());
                if (Strings.isBlank(location)) {
                    log.warn("file import failed, redirect without location, url={}", current);
                    throw new BusinessException(BasisErrorCode.FILE_IMPORT_FAILED);
                }
                if (hop == maxRedirects) {
                    log.warn("file import rejected, too many redirects, url={}", url);
                    throw new BusinessException(BasisErrorCode.FILE_IMPORT_REJECTED);
                }
                current = current.resolve(location);
                continue;
            }
            if (status < 200 || status >= 300) {
                closeQuietly(response.body());
                log.warn("file import failed, status={}, url={}", status, current);
                throw new BusinessException(BasisErrorCode.FILE_IMPORT_FAILED);
            }
            InputStream body = response.body();
            if (Objects.isNull(body)) {
                log.warn("file import failed, empty body, url={}", current);
                throw new BusinessException(BasisErrorCode.FILE_IMPORT_FAILED);
            }
            Long contentLength = response.contentLength();
            if (Objects.nonNull(contentLength) && contentLength > maxBytes) {
                closeQuietly(body);
                throw new BusinessException(BasisErrorCode.FILE_TOO_LARGE,
                    fileProperties.getImport().getMaxSize().toString());
            }
            return body;
        }
        log.warn("file import rejected, too many redirects, url={}", url);
        throw new BusinessException(BasisErrorCode.FILE_IMPORT_REJECTED);
    }

    private ImportHttpResult httpGet(URI uri) {
        FileProperties.Import importProps = fileProperties.getImport();
        HttpRequest request = HttpRequest.newBuilder(uri)
            .timeout(importProps.getReadTimeout())
            .GET()
            .build();
        try {
            HttpResponse<InputStream> response = importHttpClient.send(request,
                HttpResponse.BodyHandlers.ofInputStream());
            long contentLength = response.headers().firstValueAsLong(HttpHeaders.CONTENT_LENGTH).orElse(-1L);
            return new ImportHttpResult(
                response.statusCode(),
                response.headers().firstValue(HttpHeaders.LOCATION).orElse(null),
                contentLength >= 0 ? contentLength : null,
                response.body());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new BusinessException(BasisErrorCode.FILE_IMPORT_FAILED);
        } catch (IOException ex) {
            throw new BusinessException(BasisErrorCode.FILE_IMPORT_FAILED, ex);
        }
    }

    static void validateImportUri(URI uri) {
        String scheme = uri.getScheme();
        if (Objects.isNull(scheme)) {
            throw new BusinessException(BasisErrorCode.FILE_IMPORT_REJECTED);
        }
        String normalized = scheme.toLowerCase(Locale.ROOT);
        if (!normalized.equals(SCHEME_HTTP) && !normalized.equals(SCHEME_HTTPS)) {
            throw new BusinessException(BasisErrorCode.FILE_IMPORT_REJECTED);
        }
        String host = uri.getHost();
        if (Strings.isBlank(host)) {
            throw new BusinessException(BasisErrorCode.FILE_IMPORT_REJECTED);
        }
        String hostLower = host.toLowerCase(Locale.ROOT);
        if (BLOCKED_HOSTS.contains(hostLower)) {
            throw new BusinessException(BasisErrorCode.FILE_IMPORT_REJECTED);
        }
        InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(host);
        } catch (UnknownHostException ex) {
            log.warn("file import failed, resolve host={}, url={}", host, uri);
            throw new BusinessException(BasisErrorCode.FILE_IMPORT_FAILED);
        }
        for (InetAddress address : addresses) {
            if (isBlockedAddress(address)) {
                throw new BusinessException(BasisErrorCode.FILE_IMPORT_REJECTED);
            }
        }
    }

    private static boolean isBlockedAddress(InetAddress address) {
        if (address.isAnyLocalAddress()
            || address.isLoopbackAddress()
            || address.isLinkLocalAddress()
            || address.isSiteLocalAddress()
            || address.isMulticastAddress()) {
            return true;
        }
        byte[] raw = address.getAddress();
        if (raw.length == 16 && isIpv6UniqueLocal(raw)) {
            return true;
        }
        if (raw.length == 4 && isCloudMetadataIpv4(raw)) {
            return true;
        }

        return raw.length == 16 && isIpv4Mapped(raw) && isCloudMetadataIpv4(new byte[]{raw[12], raw[13], raw[14], raw[15]});
    }

    private static boolean isIpv6UniqueLocal(byte[] raw) {
        return (raw[0] & 0xfe) == 0xfc;
    }

    private static boolean isCloudMetadataIpv4(byte[] raw) {
        // 云厂商元数据地址：169.254.169.254、100.100.100.200
        return (raw[0] == (byte) 169 && raw[1] == (byte) 254 && raw[2] == (byte) 169 && raw[3] == (byte) 254)
            || (raw[0] == 100 && raw[1] == 100 && raw[2] == 100 && raw[3] == (byte) 200);
    }

    private static boolean isIpv4Mapped(byte[] raw) {
        for (int i = 0; i < 10; i++) {
            if (raw[i] != 0) {
                return false;
            }
        }
        return raw[10] == (byte) 0xff && raw[11] == (byte) 0xff;
    }

    private static void closeQuietly(@Nullable InputStream stream) {
        if (Objects.isNull(stream)) {
            return;
        }
        try {
            stream.close();
        } catch (IOException ignored) {
            // ignore
        }
    }

    void setImportHttp(Function<URI, ImportHttpResult> importHttp) {
        this.importHttp = importHttp;
    }

    private static String digestHex(InputStream content) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance(SHA_256);
            try (DigestInputStream digestStream = new DigestInputStream(content, digest)) {
                digestStream.transferTo(OutputStream.nullOutputStream());
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException ex) {
            throw new BusinessException(SystemErrorCode.SYSTEM_INTERNAL_ERROR, ex.getMessage());
        }
    }

    private FileObjectPo newFileObject(Long organId, String fileKey, String name, String contentType,
                                       long size, String sha256, @Nullable Long storageId, String storagePath,
                                       byte publicFlag, String source) {
        FileObjectPo entity = new FileObjectPo();
        entity.setId(idGenerator.generateId());
        entity.setOrganId(organId);
        entity.setUserId(PrincipalContextHolder.getUserId());
        entity.setFileKey(fileKey);
        entity.setName(name);
        entity.setContentType(contentType);
        entity.setSize(size);
        entity.setSha256(sha256);
        entity.setStorageId(storageId);
        entity.setStoragePath(storagePath);
        entity.setRetention(Objects.isNull(storageId)
            ? FileRetention.TRANSIENT.name()
            : FileRetention.PERSISTENT.name());
        entity.setPublicFlag(publicFlag);
        entity.setSource(source);
        LocalDateTime now = Moments.now();
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        return entity;
    }

    private void insertEntity(FileObjectPo entity) {
        int success = fileObjectDao.insert(entity);
        Asserts.greaterThan(success, 0, SystemErrorCode.CREATE_DATA_ERROR);
    }

    private static void safeDelete(FileStorage storage, String storagePath) {
        try {
            storage.delete(storagePath);
        } catch (RuntimeException ex) {
            log.warn("failed to rollback stored file, path={}", storagePath, ex);
        }
    }

    private void assertCurrentOrgan(Long organId) {
        Long current = PrincipalContextHolder.getOrganId();
        if (!Objects.equals(current, organId)) {
            throw new BusinessException(BasisErrorCode.FILE_UPLOAD_INVALID);
        }
    }

    private static int maxPartNumber(long size, long partSize) {
        return (int) ((size + partSize - 1) / partSize);
    }

    private static void assertPartsComplete(List<StoragePart> parts, long expectedSize, long partSize) {
        int expectedCount = maxPartNumber(expectedSize, partSize);
        if (parts.size() != expectedCount) {
            log.warn("multipart parts missing, actual={}, expected={}", parts.size(), expectedCount);
            throw new BusinessException(BasisErrorCode.FILE_PART_INVALID);
        }
        long total = 0L;
        for (int i = 0, n = parts.size(); i < n; i++) {
            StoragePart part = parts.get(i);
            if (part.partNumber() != i + 1) {
                log.warn("multipart parts not sequential, index={}, partNumber={}", i, part.partNumber());
                throw new BusinessException(BasisErrorCode.FILE_PART_INVALID);
            }
            total += part.size();
        }
        if (total != expectedSize) {
            log.warn("multipart total size mismatch, actual={}, expected={}", total, expectedSize);
            throw new BusinessException(BasisErrorCode.FILE_PART_INVALID);
        }
    }

    String signLink(String fileKey, long expires) {
        return sign(fileKey + "." + expires);
    }

    boolean verifyLinkSign(String fileKey, long expires, String signature) {
        if (Strings.isBlank(signature) || expires < Instant.now().getEpochSecond()) {
            return false;
        }
        return verify(fileKey + "." + expires, signature);
    }

    String issueUploadToken(UploadToken token) {
        String json = JSON.obj2str(token);
        String payload = BASE64_URL_ENCODER.encodeToString(json.getBytes(StandardCharsets.UTF_8));
        return payload + "." + sign(payload);
    }

    UploadToken parseUploadToken(String uploadToken) {
        if (Strings.isBlank(uploadToken)) {
            throw new BusinessException(BasisErrorCode.FILE_UPLOAD_INVALID);
        }
        int dot = uploadToken.indexOf('.');
        if (dot <= 0 || dot >= uploadToken.length() - 1) {
            throw new BusinessException(BasisErrorCode.FILE_UPLOAD_INVALID);
        }
        String payload = uploadToken.substring(0, dot);
        String signature = uploadToken.substring(dot + 1);
        if (!verify(payload, signature)) {
            throw new BusinessException(BasisErrorCode.FILE_UPLOAD_INVALID);
        }
        try {
            String json = new String(BASE64_URL_DECODER.decode(payload), StandardCharsets.UTF_8);
            UploadToken token = JSON.str2obj(json, UploadToken.class);
            if (Objects.isNull(token) || token.expires() < Instant.now().getEpochSecond()) {
                throw new BusinessException(BasisErrorCode.FILE_UPLOAD_INVALID);
            }
            return token;
        } catch (BusinessException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new BusinessException(BasisErrorCode.FILE_UPLOAD_INVALID);
        }
    }

    private String sign(String payload) {
        return BASE64_URL_ENCODER.encodeToString(hmac(requireSignKey(), payload));
    }

    private boolean verify(String payload, String signature) {
        try {
            byte[] expected = hmac(requireSignKey(), payload);
            byte[] actual = BASE64_URL_DECODER.decode(signature);
            return MessageDigest.isEqual(expected, actual);
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private byte[] requireSignKey() {
        String signKey = fileProperties.getSignKey();
        if (Strings.isBlank(signKey)) {
            throw new BusinessException(BasisErrorCode.FILE_SIGN_KEY_MISSING);
        }
        try {
            return BASE64_DECODER.decode(signKey);
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(BasisErrorCode.FILE_SIGN_KEY_MISSING);
        }
    }

    private static byte[] hmac(byte[] key, String message) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(key, HMAC_ALGORITHM));
            return mac.doFinal(message.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException | InvalidKeyException ex) {
            throw new BusinessException(SystemErrorCode.SYSTEM_INTERNAL_ERROR, ex.getMessage());
        }
    }

    record UploadToken(Long organId, @Nullable Long userId, String fileKey, String storagePath,
                       @Nullable Long storageId, String uploadId, long expires, String name, long size) {
    }

    /**
     * 导入 HTTP 响应（测试可构造）。
     *
     * @param status        状态码
     * @param location      重定向地址
     * @param contentLength Content-Length，未知时为 null
     * @param body          响应体
     */
    record ImportHttpResult(int status, @Nullable String location, @Nullable Long contentLength,
                            @Nullable InputStream body) {
    }
}
