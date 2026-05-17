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
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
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
        String expectedEtag = sha256Hex("hello");

        PutObjectResult result = provider.put(profile, createTextRequest(objectKey, "hello", Map.of("author", "codex"), true));

        assertEquals(5L, result.contentLength());
        assertEquals(expectedEtag, result.etag());

        try (StoredObject object = provider.get(profile, new GetObjectRequest(objectKey))) {
            assertEquals("hello", new String(object.content().readAllBytes(), StandardCharsets.UTF_8));
            assertEquals(CONTENT_TYPE_TEXT, object.contentType());
            assertEquals("codex", object.metadata().get("author"));
        }

        ObjectMetadata metadata = provider.stat(profile, new StatObjectRequest(objectKey));
        assertEquals(CONTENT_TYPE_TEXT, metadata.contentType());
        assertEquals(expectedEtag, metadata.etag());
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
     * 验证归一化后落到 bucket 根目录的对象键会被拒绝。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectObjectKeyResolvingToBucketRoot() {
        LocalFileSystemStorageProvider provider = provider();
        StorageProfile profile = createProfile();

        assertThrows(StorageInvalidRequestException.class, () ->
            provider.get(profile, new GetObjectRequest("images/.."))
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
     * 验证空请求会优先触发参数校验。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNullRequestBeforeAccessingObjectKey() {
        LocalFileSystemStorageProvider provider = provider();
        StorageProfile profile = createProfile();

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            provider.exists(profile, null)
        );

        assertEquals("request must not be null", error.getMessage());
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
     * 验证 delete 不会把目录当成对象删除。
     *
     * @throws IOException 预置目录失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldIgnoreDirectoryWhenDeletingObject() throws IOException {
        LocalFileSystemStorageProvider provider = provider();
        StorageProfile profile = createProfile();
        String objectKey = "images/dir-object";
        Path objectPath = new LocalFsPaths().objectPath(profile, objectKey);
        Files.createDirectories(objectPath);

        provider.delete(profile, new DeleteObjectRequest(objectKey));

        assertTrue(Files.isDirectory(objectPath));
        assertFalse(provider.exists(profile, new ExistsObjectRequest(objectKey)));
    }

    /**
     * 验证 delete 不会把目录型元数据路径删除。
     *
     * @throws IOException 预置目录失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldIgnoreDirectoryWhenDeletingMetadataPath() throws IOException {
        LocalFileSystemStorageProvider provider = provider();
        StorageProfile profile = createProfile();
        String objectKey = "images/meta-dir-object.txt";
        Path metadataPath = metadataPath(profile, objectKey);
        Files.createDirectories(metadataPath);

        provider.delete(profile, new DeleteObjectRequest(objectKey));

        assertTrue(Files.isDirectory(metadataPath));
    }

    /**
     * 验证读取对象时会拒绝符号链接形式的元数据路径。
     *
     * @throws IOException 预置环境失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectSymbolicLinkMetadataWhenReadingObject() throws IOException {
        LocalFileSystemStorageProvider provider = provider();
        StorageProfile profile = createProfile();
        String objectKey = "images/link-metadata-read.txt";
        Path metadataPath = metadataPath(profile, objectKey);
        Path objectPath = new LocalFsPaths().objectPath(profile, objectKey);
        Path externalMetadata = tempDir.resolve("external-read.meta");
        Files.writeString(externalMetadata, "contentType=text/plain");
        provider.put(profile, createTextRequest(objectKey, "hello", Map.of(), true));
        Files.deleteIfExists(metadataPath);
        Files.createSymbolicLink(metadataPath, externalMetadata);

        assertTrue(Files.isSymbolicLink(metadataPath));
        assertThrows(StorageOperationException.class, () ->
            provider.get(profile, new GetObjectRequest(objectKey))
        );
        assertTrue(Files.exists(objectPath, LinkOption.NOFOLLOW_LINKS));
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

        provider.put(profile, createTextRequest(objectKey, "first", Map.of("author", "first"), true));

        assertThrows(StorageConflictException.class, () ->
            provider.put(profile, createTextRequest(objectKey, "second", Map.of("author", "second"), false))
        );

        try (StoredObject object = provider.get(profile, new GetObjectRequest(objectKey))) {
            assertEquals("first", new String(object.content().readAllBytes(), StandardCharsets.UTF_8));
            assertEquals("first", object.metadata().get("author"));
        } catch (IOException error) {
            throw new AssertionError(error);
        }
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
        String expectedEtag = sha256Hex("hello");

        PutObjectResult result = provider.put(profile, new PutObjectRequest(
            "images/actual-length.txt",
            new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)),
            99L,
            CONTENT_TYPE_TEXT,
            Map.of(),
            true
        ));

        assertEquals(5L, result.contentLength());
        assertEquals(expectedEtag, result.etag());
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
     * 验证覆盖写入时内容复制失败会恢复旧对象。
     *
     * @throws IOException 预置失败环境时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRestorePreviousObjectWhenOverwriteCopyFails() throws IOException {
        LocalFileSystemStorageProvider provider = provider();
        StorageProfile profile = createProfile();
        String objectKey = "images/restore-previous.txt";

        provider.put(profile, createTextRequest(objectKey, "first", Map.of("author", "first"), true));
        assertThrows(StorageOperationException.class, () ->
            provider.put(profile, createFailingRequest(objectKey, "second", Map.of("author", "second"), true))
        );

        try (StoredObject object = provider.get(profile, new GetObjectRequest(objectKey))) {
            assertEquals("first", new String(object.content().readAllBytes(), StandardCharsets.UTF_8));
            assertEquals("first", object.metadata().get("author"));
        }
    }

    /**
     * 验证覆盖写入不会把目录型旧对象路径替换成文件。
     *
     * @throws IOException 预置目录失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectOverwriteWhenTargetPathIsDirectory() throws IOException {
        LocalFileSystemStorageProvider provider = provider();
        StorageProfile profile = createProfile();
        String objectKey = "images/directory-target.txt";
        Path objectPath = new LocalFsPaths().objectPath(profile, objectKey);
        Files.createDirectories(objectPath);

        assertThrows(StorageOperationException.class, () ->
            provider.put(profile, createTextRequest(objectKey, "hello", Map.of("author", "codex"), true))
        );

        assertTrue(Files.isDirectory(objectPath));
        assertFalse(provider.exists(profile, new ExistsObjectRequest(objectKey)));
    }

    /**
     * 验证写入对象时会拒绝符号链接形式的元数据路径。
     *
     * @throws IOException 预置环境失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectSymbolicLinkMetadataWhenWritingObject() throws IOException {
        LocalFileSystemStorageProvider provider = provider();
        StorageProfile profile = createProfile();
        String objectKey = "images/link-metadata-write.txt";
        Path metadataPath = metadataPath(profile, objectKey);
        Path externalMetadata = tempDir.resolve("external-write.meta");
        Files.writeString(externalMetadata, "contentType=text/plain");
        provider.put(profile, createTextRequest(objectKey, "first", Map.of("author", "first"), true));
        Files.deleteIfExists(metadataPath);
        Files.createSymbolicLink(metadataPath, externalMetadata);

        assertThrows(StorageOperationException.class, () ->
            provider.put(profile, createTextRequest(objectKey, "second", Map.of("author", "second"), true))
        );

        assertTrue(Files.isSymbolicLink(metadataPath));
        assertThrows(StorageOperationException.class, () ->
            provider.get(profile, new GetObjectRequest(objectKey))
        );
        assertThrows(StorageOperationException.class, () ->
            provider.stat(profile, new StatObjectRequest(objectKey))
        );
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

    /**
     * 构建在复制阶段失败的写入请求。
     *
     * @param objectKey 对象键
     * @param content 文本内容
     * @param metadata 元数据
     * @param overwrite 是否允许覆盖
     * @return 会在读取阶段抛出异常的请求
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private PutObjectRequest createFailingRequest(
        String objectKey,
        String content,
        Map<String, String> metadata,
        boolean overwrite
    ) {
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        return new PutObjectRequest(
            objectKey,
            new FailingInputStream(bytes),
            bytes.length,
            CONTENT_TYPE_TEXT,
            metadata,
            overwrite
        );
    }

    /**
     * 计算文本内容的 SHA-256 etag。
     *
     * @param content 文本内容
     * @return 十六进制摘要
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private String sha256Hex(String content) {
        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            byte[] digest = messageDigest.digest(content.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(digest.length * 2);

            for (byte value : digest) {
                builder.append(String.format("%02x", value));
            }

            return builder.toString();
        } catch (NoSuchAlgorithmException error) {
            throw new AssertionError(error);
        }
    }

    /**
     * 在读取结束后抛出异常的输入流。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private static final class FailingInputStream extends InputStream {

        private final byte[] data;
        private final int failureIndex;
        private int index;

        /**
         * 创建失败输入流。
         *
         * @param data 预置字节内容
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        private FailingInputStream(byte[] data) {
            this.data = data;
            this.failureIndex = Math.max(1, data.length / 2);
        }

        /**
         * 逐字节读取并在末尾抛出异常。
         *
         * @return 读取到的字节；末尾返回前抛出异常
         * @throws IOException 读取结束时抛出
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public int read() throws IOException {
            if (index == failureIndex) {
                throw new IOException("simulated copy failure");
            } else {
                if (index < data.length) {
                    return data[index++] & 0xFF;
                } else {
                    return -1;
                }
            }
        }
    }
}
