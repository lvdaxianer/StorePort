package cc.lvdaxianerplus.storeport.provider.localfs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidRequestException;
import cc.lvdaxianerplus.storeport.core.exception.StorageNotFoundException;
import cc.lvdaxianerplus.storeport.core.model.DeleteObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ExistsObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.GetObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.PutObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.StoredObject;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalFileSystemStorageProviderTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldStoreAndReadHierarchicalObjectKey() throws IOException {
        LocalFileSystemStorageProvider provider = new LocalFileSystemStorageProvider();
        StorageProfile profile = StorageProfile.builder()
            .profileId("local-dev")
            .providerType("localfs")
            .bucket("assets")
            .properties(Map.of("rootDir", tempDir.toString()))
            .build();

        provider.put(profile, new PutObjectRequest(
            "images/2026/a.txt",
            new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)),
            5L,
            "text/plain",
            Map.of("author", "codex"),
            true
        ));

        try (StoredObject object = provider.get(profile, new GetObjectRequest("images/2026/a.txt"))) {
            assertEquals("hello", new String(object.content().readAllBytes(), StandardCharsets.UTF_8));
        }

        assertTrue(provider.exists(profile, new ExistsObjectRequest("images/2026/a.txt")));
    }

    @Test
    void shouldRejectPathTraversal() {
        LocalFileSystemStorageProvider provider = new LocalFileSystemStorageProvider();
        StorageProfile profile = StorageProfile.builder()
            .profileId("local-dev")
            .providerType("localfs")
            .bucket("assets")
            .properties(Map.of("rootDir", tempDir.toString()))
            .build();

        assertThrows(StorageInvalidRequestException.class, () ->
            provider.get(profile, new GetObjectRequest("../secret.txt"))
        );
    }

    @Test
    void shouldDeleteStoredObject() {
        LocalFileSystemStorageProvider provider = new LocalFileSystemStorageProvider();
        StorageProfile profile = StorageProfile.builder()
            .profileId("local-dev")
            .providerType("localfs")
            .bucket("assets")
            .properties(Map.of("rootDir", tempDir.toString()))
            .build();

        provider.put(profile, new PutObjectRequest(
            "images/delete-me.txt",
            new ByteArrayInputStream("bye".getBytes(StandardCharsets.UTF_8)),
            3L,
            "text/plain",
            Map.of(),
            true
        ));

        provider.delete(profile, new DeleteObjectRequest("images/delete-me.txt"));

        assertFalse(provider.exists(profile, new ExistsObjectRequest("images/delete-me.txt")));
        assertThrows(StorageNotFoundException.class, () ->
            provider.get(profile, new GetObjectRequest("images/delete-me.txt"))
        );
    }
}
