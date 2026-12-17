package com.g2rain.basis.config;

import com.g2rain.basis.dao.FileStorageDao;
import com.g2rain.basis.storage.StorageRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;

class FileConfigurationTest {

    @Test
    void buildRegistry_shouldRejectDuplicateBlankLongAndMissingWorkspace() {
        assertThrows(IllegalStateException.class, () -> FileConfiguration.buildRegistry(properties(
            "local-main",
            config("local-main", "/tmp/a"),
            config("local-main", "/tmp/b")
        ), mock(FileStorageDao.class)));

        assertThrows(IllegalStateException.class, () -> FileConfiguration.buildRegistry(properties(
            "local-main",
            config(" ", "/tmp/a")
        ), mock(FileStorageDao.class)));

        assertThrows(IllegalStateException.class, () -> FileConfiguration.buildRegistry(properties(
            "local-main",
            config("x".repeat(33), "/tmp/a")
        ), mock(FileStorageDao.class)));

        assertThrows(IllegalStateException.class, () -> FileConfiguration.buildRegistry(properties(
            "missing",
            config("local-main", "/tmp/a")
        ), mock(FileStorageDao.class)));
    }

    @Test
    void buildRegistry_shouldRegisterWorkspace() {
        StorageRegistry registry = FileConfiguration.buildRegistry(properties(
            "local-main",
            config("local-main", "/tmp/a")
        ), mock(FileStorageDao.class));
        assertNotNull(registry.workspace());
        assertSame(registry.workspace(), registry.workspace());
    }

    private static FileProperties properties(String workspace, FileProperties.Local... locals) {
        FileProperties properties = new FileProperties();
        FileProperties.Storage storage = new FileProperties.Storage();
        storage.setWorkspace(workspace);
        storage.setLocal(List.of(locals));
        properties.setStorage(storage);
        return properties;
    }

    private static FileProperties.Local config(String platform, String root) {
        FileProperties.Local config = new FileProperties.Local();
        config.setPlatform(platform);
        config.setRoot(root);
        return config;
    }
}
