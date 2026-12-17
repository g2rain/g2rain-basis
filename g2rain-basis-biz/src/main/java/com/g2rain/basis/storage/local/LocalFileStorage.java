package com.g2rain.basis.storage.local;

import com.g2rain.basis.enums.BasisErrorCode;
import com.g2rain.basis.storage.FileStorage;
import com.g2rain.basis.storage.MultipartStorage;
import com.g2rain.basis.storage.StoragePart;
import com.g2rain.common.exception.BusinessException;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * 本地磁盘文件存储（支持分片）。
 *
 * @author alpha
 * @since 2026/12/11
 */
public class LocalFileStorage implements MultipartStorage {

    private static final String PARTS_SUFFIX = ".parts";

    private final Path root;

    public LocalFileStorage(Path root) {
        this.root = root.toAbsolutePath().normalize();
    }

    @Override
    public void write(String path, InputStream content) {
        Path target = resolve(path);
        try {
            Path parent = target.getParent();
            if (Objects.nonNull(parent)) {
                Files.createDirectories(parent);
            }
            Files.copy(content, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw storageFailed(path, ex);
        }
    }

    @Override
    public InputStream open(String path) {
        try {
            return Files.newInputStream(resolve(path));
        } catch (IOException ex) {
            throw storageFailed(path, ex);
        }
    }

    @Override
    public void delete(String path) {
        try {
            Files.deleteIfExists(resolve(path));
        } catch (IOException ex) {
            throw storageFailed(path, ex);
        }
    }

    @Override
    public void copyFrom(FileStorage source, String sourcePath, String path) {
        if (source instanceof LocalFileStorage localSource) {
            Path target = resolve(path);
            try {
                Path parent = target.getParent();
                if (Objects.nonNull(parent)) {
                    Files.createDirectories(parent);
                }
                Files.copy(localSource.resolve(sourcePath), target, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ex) {
                throw storageFailed(path, ex);
            }
            return;
        }
        MultipartStorage.super.copyFrom(source, sourcePath, path);
    }

    @Override
    public String initiateParts(String path) {
        Path fileName = resolve(path).getFileName();
        if (Objects.isNull(fileName)) {
            throw new BusinessException(BasisErrorCode.FILE_STORAGE_FAILED, path);
        }
        Path partsDir = partsDirectory(path);
        try {
            Files.createDirectories(partsDir);
        } catch (IOException ex) {
            throw storageFailed(path, ex);
        }
        return fileName.toString();
    }

    @Override
    public void writePart(String path, String uploadId, int partNumber, InputStream content) {
        Path partFile = partFile(path, uploadId, partNumber);
        try {
            Path parent = partFile.getParent();
            if (Objects.nonNull(parent)) {
                Files.createDirectories(parent);
            }
            Files.copy(content, partFile, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw storageFailed(path, ex);
        }
    }

    @Override
    public List<StoragePart> listParts(String path, String uploadId) {
        Path partsDir = partsDirectory(path);
        if (!Files.isDirectory(partsDir)) {
            return List.of();
        }
        List<StoragePart> parts = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(partsDir)) {
            for (Path entry : stream) {
                if (!Files.isRegularFile(entry)) {
                    continue;
                }
                String name = entry.getFileName().toString();
                int partNumber;
                try {
                    partNumber = Integer.parseInt(name);
                } catch (NumberFormatException ignored) {
                    continue;
                }
                parts.add(new StoragePart(partNumber, Files.size(entry)));
            }
        } catch (IOException ex) {
            throw storageFailed(path, ex);
        }
        parts.sort(Comparator.comparingInt(StoragePart::partNumber));
        return parts;
    }

    @Override
    public void completeParts(String path, String uploadId) {
        List<StoragePart> parts = listParts(path, uploadId);
        Path target = resolve(path);
        try {
            Path parent = target.getParent();
            if (Objects.nonNull(parent)) {
                Files.createDirectories(parent);
            }
            try (OutputStream out = Files.newOutputStream(target)) {
                for (StoragePart part : parts) {
                    Files.copy(partFile(path, uploadId, part.partNumber()), out);
                }
            }
            deletePartsDirectory(partsDirectory(path));
        } catch (IOException ex) {
            throw storageFailed(path, ex);
        }
    }

    @Override
    public void abortParts(String path, String uploadId) {
        try {
            deletePartsDirectory(partsDirectory(path));
        } catch (IOException ex) {
            throw storageFailed(path, ex);
        }
    }

    Path resolve(String path) {
        Path target = root.resolve(path).normalize();
        if (!target.startsWith(root)) {
            throw new BusinessException(BasisErrorCode.FILE_STORAGE_FAILED, path);
        }
        return target;
    }

    private Path partsDirectory(String path) {
        return resolve(path + PARTS_SUFFIX);
    }

    private Path partFile(String path, String uploadId, int partNumber) {
        Path fileName = resolve(path).getFileName();
        if (Objects.isNull(fileName) || !fileName.toString().equals(uploadId)) {
            throw new BusinessException(BasisErrorCode.FILE_STORAGE_FAILED, path);
        }
        return partsDirectory(path).resolve(Integer.toString(partNumber));
    }

    private static void deletePartsDirectory(Path directory) throws IOException {
        if (!Files.exists(directory)) {
            return;
        }
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory)) {
            for (Path entry : stream) {
                Files.deleteIfExists(entry);
            }
        }
        Files.deleteIfExists(directory);
    }

    private static BusinessException storageFailed(String path, Exception cause) {
        return new BusinessException(BasisErrorCode.FILE_STORAGE_FAILED, cause, path);
    }
}
