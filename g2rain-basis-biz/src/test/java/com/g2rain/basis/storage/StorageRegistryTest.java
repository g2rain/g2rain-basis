package com.g2rain.basis.storage;

import com.g2rain.basis.enums.BasisErrorCode;
import com.g2rain.common.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StorageRegistryTest {

    @Test
    void of_shouldResolveByPlatformName() {
        FileStorage storage = new StubFileStorage("plain");
        StorageRegistry registry = new StorageRegistry(Map.of("plain", storage), "plain");
        assertEquals("plain", registry.of("plain").platform());
        assertEquals("plain", registry.current().platform());
    }

    @Test
    void multipart_shouldRejectNonMultipartStorage() {
        FileStorage storage = new StubFileStorage("plain");
        StorageRegistry registry = new StorageRegistry(Map.of("plain", storage), "plain");
        BusinessException ex = assertThrows(BusinessException.class, () -> registry.multipart("plain"));
        assertEquals(BasisErrorCode.FILE_MULTIPART_UNSUPPORTED.code(), ex.getErrorCode());
    }

    private static final class StubFileStorage implements FileStorage {

        private final String platform;

        private StubFileStorage(String platform) {
            this.platform = platform;
        }

        @Override
        public String platform() {
            return platform;
        }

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
