package com.g2rain.basis.storage.local;

import com.g2rain.basis.config.FileProperties;
import com.g2rain.basis.enums.BasisErrorCode;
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
        FileProperties.Local config = new FileProperties.Local();
        config.setPlatform("local-main");
        config.setRoot(tempDir.toString());
        storage = new LocalFileStorage(config);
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
