package com.g2rain.basis.storage.local;

import com.g2rain.basis.enums.BasisErrorCode;
import com.g2rain.basis.storage.FileStorage;
import com.g2rain.basis.storage.StoragePart;
import com.g2rain.common.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalFileStorageTest {

    @TempDir
    Path tempDir;

    private LocalFileStorage storage;

    @BeforeEach
    void setUp() {
        storage = new LocalFileStorage(tempDir);
    }

    @Test
    void write_open_delete_shouldRoundTrip() throws Exception {
        byte[] payload = "hello-file".getBytes(StandardCharsets.UTF_8);
        storage.write("a/b/c.txt", new ByteArrayInputStream(payload));

        try (InputStream in = storage.open("a/b/c.txt")) {
            assertArrayEquals(payload, in.readAllBytes());
        }

        storage.delete("a/b/c.txt");
        assertFalse(Files.exists(tempDir.resolve("a/b/c.txt")));
    }

    @Test
    void resolve_shouldRejectPathTraversal() {
        BusinessException ex = assertThrows(BusinessException.class,
            () -> storage.resolve("../outside.txt"));
        assertEquals(BasisErrorCode.FILE_STORAGE_FAILED.code(), ex.getErrorCode());
    }

    @Test
    void copyFrom_localToLocal_shouldUseFilesCopy() throws Exception {
        Path otherRoot = tempDir.resolve("other");
        Files.createDirectories(otherRoot);
        LocalFileStorage source = new LocalFileStorage(otherRoot);
        byte[] payload = "copy-me".getBytes(StandardCharsets.UTF_8);
        source.write("src/a.txt", new ByteArrayInputStream(payload));

        storage.copyFrom(source, "src/a.txt", "dst/a.txt");
        try (InputStream in = storage.open("dst/a.txt")) {
            assertArrayEquals(payload, in.readAllBytes());
        }
        assertTrue(Files.isRegularFile(tempDir.resolve("dst/a.txt")));
    }

    @Test
    void copyFrom_nonLocalSource_shouldUseMultipartSuperStreamCopy() throws Exception {
        byte[] payload = "stream-copy".getBytes(StandardCharsets.UTF_8);
        AtomicBoolean opened = new AtomicBoolean(false);
        FileStorage remote = new FileStorage() {
            @Override
            public void write(String path, InputStream content) {
                throw new UnsupportedOperationException();
            }

            @Override
            public InputStream open(String path) {
                opened.set(true);
                return new ByteArrayInputStream(payload);
            }

            @Override
            public void delete(String path) {
                throw new UnsupportedOperationException();
            }
        };

        storage.copyFrom(remote, "remote.bin", "out.bin");
        assertTrue(opened.get());
        try (InputStream in = storage.open("out.bin")) {
            assertArrayEquals(payload, in.readAllBytes());
        }
        assertFalse(Files.exists(tempDir.resolve("remote.bin")));
    }

    @Test
    void multipart_shouldSupportOutOfOrderAndAbort() throws Exception {
        String path = "org/20261211/fo_demo";
        String uploadId = storage.initiateParts(path);
        storage.writePart(path, uploadId, 2, new ByteArrayInputStream("two".getBytes(StandardCharsets.UTF_8)));
        storage.writePart(path, uploadId, 1, new ByteArrayInputStream("one".getBytes(StandardCharsets.UTF_8)));

        List<StoragePart> parts = storage.listParts(path, uploadId);
        assertEquals(2, parts.size());
        assertEquals(1, parts.get(0).partNumber());
        assertEquals(2, parts.get(1).partNumber());

        storage.completeParts(path, uploadId);
        try (InputStream in = storage.open(path)) {
            assertEquals("onetwo", new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        assertFalse(Files.exists(tempDir.resolve(path + ".parts")));

        String abortPath = path + "-abort";
        String abortId = storage.initiateParts(abortPath);
        storage.writePart(abortPath, abortId, 1, new ByteArrayInputStream("x".getBytes(StandardCharsets.UTF_8)));
        storage.abortParts(abortPath, abortId);
        assertFalse(Files.exists(tempDir.resolve(abortPath + ".parts")));
        assertTrue(Files.notExists(tempDir.resolve(abortPath)));
    }
}
