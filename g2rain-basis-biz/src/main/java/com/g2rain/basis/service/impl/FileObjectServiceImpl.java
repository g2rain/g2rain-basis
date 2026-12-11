package com.g2rain.basis.service.impl;

import com.g2rain.basis.config.FileProperties;
import com.g2rain.basis.converter.FileObjectConverter;
import com.g2rain.basis.dao.FileObjectDao;
import com.g2rain.basis.dao.po.FileObjectPo;
import com.g2rain.basis.dto.FileObjectAddDto;
import com.g2rain.basis.dto.FileObjectDto;
import com.g2rain.basis.dto.FileObjectEditDto;
import com.g2rain.basis.dto.FileObjectSelectDto;
import com.g2rain.basis.dto.FileUploadCompleteDto;
import com.g2rain.basis.dto.FileUploadInitDto;
import com.g2rain.basis.enums.BasisErrorCode;
import com.g2rain.basis.enums.FileSource;
import com.g2rain.basis.service.FileObjectService;
import com.g2rain.basis.storage.FileStorage;
import com.g2rain.basis.storage.MultipartStorage;
import com.g2rain.basis.storage.StoragePart;
import com.g2rain.basis.storage.StorageRegistry;
import com.g2rain.basis.utils.BasisUtils;
import com.g2rain.basis.vo.FileObjectVo;
import com.g2rain.basis.vo.FilePartVo;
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
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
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
import java.nio.charset.StandardCharsets;
import java.security.DigestInputStream;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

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

    @Resource(name = "fileObjectDao")
    private FileObjectDao fileObjectDao;

    @Resource
    private StorageRegistry storageRegistry;

    @Resource
    private FileProperties fileProperties;

    private IdGenerator idGenerator;

    @Qualifier("idGenerator")
    @Autowired(required = false)
    public void setIdGenerator(IdGenerator idGenerator) {
        this.idGenerator = idGenerator;
    }

    @Override
    public List<FileObjectVo> selectList(FileObjectSelectDto selectDto) {
        return fileObjectDao.selectList(selectDto)
            .stream()
            .map(FileObjectConverter.INSTANCE::po2vo)
            .toList();
    }

    @Override
    public PageData<FileObjectVo> selectPage(PageSelectListDto<FileObjectSelectDto> selectDto) {
        Page<FileObjectPo> page = PageContext.of(selectDto.getPageNum(), selectDto.getPageSize(), () ->
            fileObjectDao.selectList(selectDto.getQuery())
        );
        List<FileObjectVo> result = page.getResult()
            .stream()
            .map(FileObjectConverter.INSTANCE::po2vo)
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
                               @Nullable Long organId) {
        long size = file.getSize();
        DataSize maxSize = fileProperties.getMaxSize();
        if (size > maxSize.toBytes()) {
            throw new BusinessException(BasisErrorCode.FILE_TOO_LARGE, maxSize.toString());
        }
        String fileName = sanitizeFileName(file.getOriginalFilename());
        Long resolvedOrganId = resolveOrganId(organId);
        String fileKey = BasisUtils.randomKey(FILE_KEY_PREFIX, FILE_KEY_LENGTH);
        String storagePath = buildStoragePath(resolvedOrganId, fileKey);
        FileStorage storage = storageRegistry.current();
        String contentType = detectContentType(file, fileName);
        String sha256 = writeWithDigest(storage, storagePath, file);
        FileObjectPo entity = newFileObject(resolvedOrganId, fileKey, fileName, contentType,
            size, sha256, storage.platform(), storagePath,
            resolvePublicFlag(publicFlag), resolveSource(source));
        try {
            insertEntity(entity);
        } catch (RuntimeException ex) {
            safeDelete(storage, storagePath);
            throw ex;
        }
        return FileObjectConverter.INSTANCE.po2vo(entity);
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
        MultipartStorage storage = storageRegistry.multipart(storageRegistry.current().platform());
        String uploadId = storage.initiateParts(storagePath);
        long expires = Instant.now().getEpochSecond() + fileProperties.getMultipart().getTtl().toSeconds();
        UploadToken token = new UploadToken(organId, userId, fileKey, storagePath, storage.platform(),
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
        MultipartStorage storage = storageRegistry.multipart(token.storage());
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
        MultipartStorage storage = storageRegistry.multipart(token.storage());
        List<StoragePart> parts = storage.listParts(token.storagePath(), token.uploadId());
        return parts.stream()
            .map(part -> new FilePartVo(part.partNumber(), part.size()))
            .toList();
    }

    @Override
    public FileObjectVo completeMultipart(FileUploadCompleteDto dto) {
        UploadToken token = parseUploadToken(dto.getUploadToken());
        assertCurrentOrgan(token.organId());
        MultipartStorage storage = storageRegistry.multipart(token.storage());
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
            token.size(), sha256, token.storage(), token.storagePath(),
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
        MultipartStorage storage = storageRegistry.multipart(token.storage());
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
        return storageRegistry.of(po.getStorage());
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

    private String detectContentType(MultipartFile file, String fileName) {
        try (InputStream in = file.getInputStream()) {
            return TIKA.detect(in, fileName);
        } catch (IOException ex) {
            throw new BusinessException(BasisErrorCode.FILE_STORAGE_FAILED, ex, fileName);
        }
    }

    private String writeWithDigest(FileStorage storage, String storagePath, MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            MessageDigest digest = MessageDigest.getInstance(SHA_256);
            DigestInputStream digestStream = new DigestInputStream(in, digest);
            storage.write(storagePath, digestStream);
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException ex) {
            throw new BusinessException(SystemErrorCode.SYSTEM_INTERNAL_ERROR, ex.getMessage());
        } catch (IOException ex) {
            throw new BusinessException(BasisErrorCode.FILE_STORAGE_FAILED, ex, storagePath);
        }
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
                                       long size, String sha256, String storage, String storagePath,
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
        entity.setStorage(storage);
        entity.setStoragePath(storagePath);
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
                       String storage, String uploadId, long expires, String name, long size) {
    }
}
