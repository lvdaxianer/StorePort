package cc.lvdaxianerplus.storeport.provider.localfs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.exception.StorageConflictException;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidConfigException;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidRequestException;
import cc.lvdaxianerplus.storeport.core.exception.StorageNotFoundException;
import cc.lvdaxianerplus.storeport.core.exception.StorageOperationException;
import cc.lvdaxianerplus.storeport.core.model.DeleteObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ExistsObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.GetObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ObjectMetadata;
import cc.lvdaxianerplus.storeport.core.model.PutObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.PutObjectResult;
import cc.lvdaxianerplus.storeport.core.model.StatObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.StoredObject;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * LocalFileSystemStorageProvider 测试。
 *
 * @author lvdaxianerplus
 * @date 2026-05-17
 */
class LocalFileSystemStorageProviderTest {

    private static final String PROFILE_ID = "local-dev";
    private static final String PROVIDER_TYPE = "localfs";
    private static final String BUCKET = "assets";
    private static final String ROOT_DIR_PROPERTY = "rootDir";
    private static final String CONTENT_TYPE_TEXT = "text/plain";

    @TempDir
    Path tempDir;

    /**
     * 验证可存储并读取分层对象键。
     *
     * @throws IOException 读取失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldStoreAndReadHierarchicalObjectKey() throws IOException {
        LocalFileSystemStorageProvider provider = provider();
        StorageProfile profile = createProfile();
        String objectKey = "images/2026/a.txt";

        PutObjectResult result = provider.put(profile, createTextRequest(objectKey, "hello", Map.of("author", "codex"), true));

        assertEquals(5L, result.contentLength());

        try (StoredObject object = provider.get(profile, new GetObjectRequest(objectKey))) {
            assertEquals("hello", new String(object.content().readAllBytes(), StandardCharsets.UTF_8));
            assertEquals(CONTENT_TYPE_TEXT, object.contentType());
            assertEquals("codex", object.metadata().get("author"));
        }

        ObjectMetadata metadata = provider.stat(profile, new StatObjectRequest(objectKey));
        assertEquals(CONTENT_TYPE_TEXT, metadata.contentType());
        assertEquals("codex", metadata.metadata().get("author"));
        assertTrue(provider.exists(profile, new ExistsObjectRequest(objectKey)));
    }

    /**
     * 验证路径穿越会被拒绝。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectPathTraversal() {
        LocalFileSystemStorageProvider provider = provider();
        StorageProfile profile = createProfile();

        assertThrows(StorageInvalidRequestException.class, () ->
            provider.get(profile, new GetObjectRequest("../secret.txt"))
        );
    }

    /**
     * 验证非法对象键字符会被转换为领域异常。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectInvalidObjectKeyCharacters() {
        LocalFileSystemStorageProvider provider = provider();
        StorageProfile profile = createProfile();

        assertThrows(StorageInvalidRequestException.class, () ->
            provider.get(profile, new GetObjectRequest("bad\u0000key.txt"))
        );
    }

    /**
     * 验证非法根目录配置会被转换为配置异常。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectInvalidRootDirectoryConfiguration() {
        LocalFileSystemStorageProvider provider = provider();
        StorageProfile profile = StorageProfile.builder()
            .profileId(PROFILE_ID)
            .providerType(PROVIDER_TYPE)
            .bucket(BUCKET)
            .properties(Map.of(ROOT_DIR_PROPERTY, "\u0000"))
            .build();

        assertThrows(StorageInvalidConfigException.class, () ->
            provider.exists(profile, new ExistsObjectRequest("images/test.txt"))
        );
    }

    /**
     * 验证删除对象后无法继续读取。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldDeleteStoredObject() {
        LocalFileSystemStorageProvider provider = provider();
        StorageProfile profile = createProfile();
        String objectKey = "images/delete-me.txt";

        provider.put(profile, createTextRequest(objectKey, "bye", Map.of(), true));

        provider.delete(profile, new DeleteObjectRequest(objectKey));

        assertFalse(provider.exists(profile, new ExistsObjectRequest(objectKey)));
        assertThrows(StorageNotFoundException.class, () ->
            provider.get(profile, new GetObjectRequest(objectKey))
        );
    }

    /**
     * 验证禁止覆盖时会返回冲突异常。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectOverwriteWhenObjectAlreadyExists() {
        LocalFileSystemStorageProvider provider = provider();
        StorageProfile profile = createProfile();
        String objectKey = "images/existing.txt";

        provider.put(profile, createTextRequest(objectKey, "first", Map.of(), true));

        assertThrows(StorageConflictException.class, () ->
            provider.put(profile, createTextRequest(objectKey, "second", Map.of(), false))
        );
    }

    /**
     * 验证写入结果返回真实落盘长度。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldReturnActualStoredLength() {
        LocalFileSystemStorageProvider provider = provider();
        StorageProfile profile = createProfile();

        PutObjectResult result = provider.put(profile, new PutObjectRequest(
            "images/actual-length.txt",
            new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)),
            99L,
            CONTENT_TYPE_TEXT,
            Map.of(),
            true
        ));

        assertEquals(5L, result.contentLength());
    }

    /**
     * 验证元数据写入失败时会回滚新创建对象。
     *
     * @throws IOException 预置失败环境时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRollbackNewObjectWhenMetadataWriteFails() throws IOException {
        LocalFileSystemStorageProvider provider = provider();
        StorageProfile profile = createProfile();
        String objectKey = "images/metadata-failure.txt";
        Path metadataPath = metadataPath(profile, objectKey);
        Files.createDirectories(metadataPath);

        assertThrows(StorageOperationException.class, () ->
            provider.put(profile, createTextRequest(objectKey, "hello", Map.of("author", "codex"), false))
        );

        assertFalse(provider.exists(profile, new ExistsObjectRequest(objectKey)));
    }

    /**
     * 构建测试 profile。
     *
     * @return 测试 profile
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StorageProfile createProfile() {
        return StorageProfile.builder()
            .profileId(PROFILE_ID)
            .providerType(PROVIDER_TYPE)
            .bucket(BUCKET)
            .properties(Map.of(ROOT_DIR_PROPERTY, tempDir.toString()))
            .build();
    }

    /**
     * 创建被测 provider。
     *
     * @return 本地文件系统 provider
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private LocalFileSystemStorageProvider provider() {
        return new LocalFileSystemStorageProvider();
    }

    /**
     * 解析对象对应的元数据路径。
     *
     * @param profile 存储 profile
     * @param objectKey 对象键
     * @return 元数据文件路径
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private Path metadataPath(StorageProfile profile, String objectKey) {
        return new LocalFsPaths().metadataPath(profile, objectKey);
    }

    /**
     * 构建文本写入请求。
     *
     * @param objectKey 对象键
     * @param content 文本内容
     * @param metadata 元数据
     * @param overwrite 是否允许覆盖
     * @return 写入请求
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private PutObjectRequest createTextRequest(
        String objectKey,
        String content,
        Map<String, String> metadata,
        boolean overwrite
    ) {
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        return new PutObjectRequest(
            objectKey,
            new ByteArrayInputStream(bytes),
            bytes.length,
            CONTENT_TYPE_TEXT,
            metadata,
            overwrite
        );
    }
}
