package com.g2rain.basis.config;

import com.g2rain.basis.storage.StorageRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FileConfigurationTest {

    @Test
    void buildRegistry_shouldRejectDuplicateBlankLongAndMissingDefault() {
        assertThrows(IllegalStateException.class, () -> FileConfiguration.buildRegistry(storage(
            "local-main",
            config("local-main", "/tmp/a"),
            config("local-main", "/tmp/b")
        )));

        assertThrows(IllegalStateException.class, () -> FileConfiguration.buildRegistry(storage(
            "local-main",
            config(" ", "/tmp/a")
        )));

        assertThrows(IllegalStateException.class, () -> FileConfiguration.buildRegistry(storage(
            "local-main",
            config("x".repeat(33), "/tmp/a")
        )));

        assertThrows(IllegalStateException.class, () -> FileConfiguration.buildRegistry(storage(
            "missing",
            config("local-main", "/tmp/a")
        )));
    }

    @Test
    void buildRegistry_shouldRegisterDefaultPlatform() {
        StorageRegistry registry = FileConfiguration.buildRegistry(storage(
            "local-main",
            config("local-main", "/tmp/a")
        ));
        assertEquals("local-main", registry.current().platform());
    }

    private static FileProperties.Storage storage(String defaultPlatform, FileProperties.Local... locals) {
        FileProperties.Storage storage = new FileProperties.Storage();
        storage.setDefaultPlatform(defaultPlatform);
        storage.setLocal(List.of(locals));
        return storage;
    }

    private static FileProperties.Local config(String platform, String root) {
        FileProperties.Local config = new FileProperties.Local();
        config.setPlatform(platform);
        config.setRoot(root);
        return config;
    }
}
