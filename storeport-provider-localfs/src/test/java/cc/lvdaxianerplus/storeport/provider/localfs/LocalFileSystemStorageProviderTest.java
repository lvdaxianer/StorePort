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
import cc.lvdaxianerplus.storeport.core.model.ListObjectsRequest;
import cc.lvdaxianerplus.storeport.core.model.ListObjectsResult;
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
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.Map;
import org.junit.jupiter.api.Assumptions;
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
     * 验证显式校验时可自动创建缺失的 rootDir 目录。
     *
     * @throws IOException 预置路径失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldCreateMissingRootDirectoryWhenValidatingProfile() throws IOException {
        LocalFileSystemStorageProvider provider = provider();
        Path missingRootDir = tempDir.resolve("missing-root");
        StorageProfile profile = StorageProfile.builder()
            .profileId(PROFILE_ID)
            .providerType(PROVIDER_TYPE)
            .bucket(BUCKET)
            .properties(Map.of(ROOT_DIR_PROPERTY, missingRootDir.toString()))
            .build();

        provider.validateProfile(profile);

        assertTrue(Files.isDirectory(missingRootDir));
    }

    /**
     * 验证显式校验会拒绝文件类型的 rootDir。
     *
     * @throws IOException 预置文件失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectFilePathWhenValidatingProfile() throws IOException {
        LocalFileSystemStorageProvider provider = provider();
        Path fileRootDir = tempDir.resolve("root-file.txt");
        Files.writeString(fileRootDir, "not-a-directory");
        StorageProfile profile = StorageProfile.builder()
            .profileId(PROFILE_ID)
            .providerType(PROVIDER_TYPE)
            .bucket(BUCKET)
            .properties(Map.of(ROOT_DIR_PROPERTY, fileRootDir.toString()))
            .build();

        StorageInvalidConfigException error = assertThrows(StorageInvalidConfigException.class, () ->
            provider.validateProfile(profile)
        );

        assertEquals("localfs rootDir must be a directory", error.getMessage());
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
     * 验证显式校验会优先拒绝空 profile。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNullProfileWhenValidatingProfile() {
        LocalFileSystemStorageProvider provider = provider();

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            provider.validateProfile(null)
        );

        assertEquals("profile must not be null", error.getMessage());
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
     * 验证可按 prefix 和 limit 列出本地对象。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldListObjectsByPrefixAndLimit() {
        LocalFileSystemStorageProvider provider = provider();
        StorageProfile profile = createProfile();

        provider.put(profile, createTextRequest("images/a.txt", "A", Map.of(), true));
        provider.put(profile, createTextRequest("images/b.txt", "B", Map.of(), true));
        provider.put(profile, createTextRequest("docs/readme.txt", "C", Map.of(), true));

        ListObjectsResult result = provider.list(profile, new ListObjectsRequest("images/", 1, null, null, false));

        assertEquals(1, result.objects().size());
        assertEquals("images/a.txt", result.objects().get(0).objectKey());
        assertTrue(result.truncated());
        assertEquals("images/a.txt", result.nextCursor());
    }

    /**
     * 验证列表接口会忽略指向外部文件的符号链接。
     *
     * @throws IOException 准备测试文件失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldIgnoreSymbolicLinkedFilesWhenListingObjects() throws IOException {
        LocalFileSystemStorageProvider provider = provider();
        StorageProfile profile = createProfile();
        Path externalFile = tempDir.resolve("external.txt");
        Path linkedObject = new LocalFsPaths().objectPath(profile, "images/linked.txt");

        Files.writeString(externalFile, "external");
        Files.createDirectories(linkedObject.getParent());

        try {
            Files.createSymbolicLink(linkedObject, externalFile);
        } catch (UnsupportedOperationException | SecurityException error) {
            Assumptions.assumeTrue(false, "current environment does not support symbolic links");
        }

        ListObjectsResult result = provider.list(profile, new ListObjectsRequest("images/", 10, null, null, false));

        assertTrue(result.objects().isEmpty());
    }

    /**
     * 验证目录视图可返回当前层对象与子目录前缀。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldListCurrentLevelObjectsAndCommonPrefixes() {
        LocalFileSystemStorageProvider provider = provider();
        StorageProfile profile = createProfile();

        provider.put(profile, createTextRequest("images/a.txt", "A", Map.of(), true));
        provider.put(profile, createTextRequest("images/2026/b.txt", "B", Map.of(), true));
        provider.put(profile, createTextRequest("images/2027/c.txt", "C", Map.of(), true));

        ListObjectsResult result = provider.list(profile, new ListObjectsRequest("images/", 10, "/", null, false));

        assertEquals(1, result.objects().size());
        assertEquals("images/a.txt", result.objects().get(0).objectKey());
        assertEquals(2, result.commonPrefixes().size());
        assertEquals("images/2026/", result.commonPrefixes().get(0));
        assertEquals("images/2027/", result.commonPrefixes().get(1));
        assertFalse(result.truncated());
    }

    /**
     * 验证平铺列表支持基于 cursor 的续读。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldContinueFlatListingFromCursor() {
        LocalFileSystemStorageProvider provider = provider();
        StorageProfile profile = createProfile();

        provider.put(profile, createTextRequest("images/a.txt", "A", Map.of(), true));
        provider.put(profile, createTextRequest("images/b.txt", "B", Map.of(), true));
        provider.put(profile, createTextRequest("images/c.txt", "C", Map.of(), true));

        ListObjectsResult result = provider.list(profile, new ListObjectsRequest("images/", 1, null, "images/a.txt", false));

        assertEquals(1, result.objects().size());
        assertEquals("images/b.txt", result.objects().get(0).objectKey());
        assertTrue(result.truncated());
        assertEquals("images/b.txt", result.nextCursor());
    }

    /**
     * 验证目录视图支持基于 cursor 的续读。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldContinueDirectoryViewFromCursor() {
        LocalFileSystemStorageProvider provider = provider();
        StorageProfile profile = createProfile();

        provider.put(profile, createTextRequest("images/a.txt", "A", Map.of(), true));
        provider.put(profile, createTextRequest("images/2026/b.txt", "B", Map.of(), true));
        provider.put(profile, createTextRequest("images/2027/c.txt", "C", Map.of(), true));

        ListObjectsResult result = provider.list(profile, new ListObjectsRequest("images/", 1, "/", "images/2026/", false));

        assertEquals(0, result.objects().size());
        assertEquals(1, result.commonPrefixes().size());
        assertEquals("images/2027/", result.commonPrefixes().get(0));
        assertTrue(result.truncated());
        assertEquals("images/2027/", result.nextCursor());
    }

    /**
     * 验证递归目录视图会展开返回全部对象。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldExpandAllObjectsWhenRecursiveDirectoryViewEnabled() {
        LocalFileSystemStorageProvider provider = provider();
        StorageProfile profile = createProfile();

        provider.put(profile, createTextRequest("images/a.txt", "A", Map.of(), true));
        provider.put(profile, createTextRequest("images/2026/b.txt", "B", Map.of(), true));
        provider.put(profile, createTextRequest("images/2027/c.txt", "C", Map.of(), true));

        ListObjectsResult result = provider.list(profile, new ListObjectsRequest("images/", 10, "/", null, true));

        assertEquals(3, result.objects().size());
        assertTrue(result.commonPrefixes().isEmpty());
        assertEquals("images/2026/b.txt", result.objects().get(0).objectKey());
        assertEquals("images/2027/c.txt", result.objects().get(1).objectKey());
        assertEquals("images/a.txt", result.objects().get(2).objectKey());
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
     * 验证同一对象键的并发写入会串行执行。
     *
     * @throws Exception 并发执行失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldSerializeConcurrentWritesForSameObjectKey() throws Exception {
        LocalFileSystemStorageProvider provider = provider();
        StorageProfile profile = createProfile();
        String objectKey = "images/concurrent-write.txt";
        CountDownLatch firstWriteStarted = new CountDownLatch(1);
        CountDownLatch allowFirstWriteToContinue = new CountDownLatch(1);
        CountDownLatch secondWriteFinished = new CountDownLatch(1);
        AtomicReference<Throwable> firstWriteError = new AtomicReference<>();
        AtomicReference<Throwable> secondWriteError = new AtomicReference<>();

        Thread firstWriter = new Thread(() -> runPut(
            provider,
            profile,
            new PutObjectRequest(
                objectKey,
                new BlockingInputStream("first".getBytes(StandardCharsets.UTF_8), firstWriteStarted, allowFirstWriteToContinue),
                5L,
                CONTENT_TYPE_TEXT,
                Map.of("author", "first"),
                true
            ),
            firstWriteError
        ), "localfs-first-writer");
        Thread secondWriter = new Thread(() -> {
            runPut(provider, profile, createTextRequest(objectKey, "second", Map.of("author", "second"), true), secondWriteError);
            secondWriteFinished.countDown();
        }, "localfs-second-writer");

        firstWriter.start();
        assertTrue(firstWriteStarted.await(2, TimeUnit.SECONDS));
        secondWriter.start();
        assertFalse(secondWriteFinished.await(200, TimeUnit.MILLISECONDS));

        allowFirstWriteToContinue.countDown();
        firstWriter.join();
        secondWriter.join();

        assertNoThreadFailure(firstWriteError);
        assertNoThreadFailure(secondWriteError);

        try (StoredObject object = provider.get(profile, new GetObjectRequest(objectKey))) {
            assertEquals("second", new String(object.content().readAllBytes(), StandardCharsets.UTF_8));
            assertEquals("second", object.metadata().get("author"));
        }

        ObjectMetadata metadata = provider.stat(profile, new StatObjectRequest(objectKey));
        assertEquals("second", metadata.metadata().get("author"));
        assertEquals(sha256Hex("second"), metadata.etag());
    }

    /**
     * 验证跨进程的同一对象键写入也会串行执行。
     *
     * @throws Exception 进程执行失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldSerializeConcurrentWritesAcrossProcessesForSameObjectKey() throws Exception {
        LocalFileSystemStorageProvider provider = provider();
        StorageProfile profile = createProfile();
        String objectKey = "images/cross-process-write.txt";
        Path startedFile = tempDir.resolve("put-started.flag");
        Path releaseFile = tempDir.resolve("put-release.flag");
        CountDownLatch secondWriteFinished = new CountDownLatch(1);
        AtomicReference<Throwable> secondWriteError = new AtomicReference<>();
        Process process = startBlockingPutProcess(objectKey, startedFile, releaseFile);
        Thread secondWriter = new Thread(() -> {
            runPut(provider, profile, createTextRequest(objectKey, "second", Map.of("author", "second"), true), secondWriteError);
            secondWriteFinished.countDown();
        }, "localfs-cross-process-writer");

        try {
            assertTrue(waitForFile(startedFile, 2_000L));
            secondWriter.start();
            assertFalse(secondWriteFinished.await(200, TimeUnit.MILLISECONDS));

            Files.createFile(releaseFile);
            int exitCode = process.waitFor();
            secondWriter.join();

            assertEquals(0, exitCode, readProcessOutput(process));
            assertNoThreadFailure(secondWriteError);

            try (StoredObject object = provider.get(profile, new GetObjectRequest(objectKey))) {
                assertEquals("second", new String(object.content().readAllBytes(), StandardCharsets.UTF_8));
                assertEquals("second", object.metadata().get("author"));
            }

            ObjectMetadata metadata = provider.stat(profile, new StatObjectRequest(objectKey));
            assertEquals("second", metadata.metadata().get("author"));
            assertEquals(sha256Hex("second"), metadata.etag());
        } finally {
            Files.deleteIfExists(releaseFile);
            Files.deleteIfExists(startedFile);
            process.destroyForcibly();
        }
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
     * 在线程中执行写入并记录异常。
     *
     * @param provider 被测 provider
     * @param profile 存储 profile
     * @param request 写入请求
     * @param errorRef 异常记录
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private void runPut(
        LocalFileSystemStorageProvider provider,
        StorageProfile profile,
        PutObjectRequest request,
        AtomicReference<Throwable> errorRef
    ) {
        try {
            provider.put(profile, request);
        } catch (Throwable error) {
            errorRef.set(error);
        }
    }

    /**
     * 断言线程执行期间没有异常。
     *
     * @param errorRef 异常记录
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private void assertNoThreadFailure(AtomicReference<Throwable> errorRef) {
        Throwable error = errorRef.get();

        if (error == null) {
            assertTrue(true);
        } else {
            throw new AssertionError(error);
        }
    }

    /**
     * 启动阻塞写入的辅助进程。
     *
     * @param objectKey 对象键
     * @param startedFile 开始标记文件
     * @param releaseFile 释放阻塞文件
     * @return 已启动进程
     * @throws IOException 启动失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private Process startBlockingPutProcess(String objectKey, Path startedFile, Path releaseFile) throws IOException {
        String javaExecutable = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        String classpath = System.getProperty("java.class.path");
        List<String> command = new ArrayList<>();
        command.add(javaExecutable);
        command.add("-cp");
        command.add(classpath);
        command.add("cc.lvdaxianerplus.storeport.provider.localfs.LocalFsBlockingPutRunner");
        command.add(tempDir.toString());
        command.add(BUCKET);
        command.add(objectKey);
        command.add(startedFile.toString());
        command.add(releaseFile.toString());

        return new ProcessBuilder(command).redirectErrorStream(true).start();
    }

    /**
     * 等待文件在限定时间内出现。
     *
     * @param path 目标文件
     * @param timeoutMillis 超时时间
     * @return 出现返回 true，否则返回 false
     * @throws InterruptedException 等待中断时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private boolean waitForFile(Path path, long timeoutMillis) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMillis);

        while (System.nanoTime() < deadline) {
            if (Files.exists(path)) {
                return true;
            } else {
                TimeUnit.MILLISECONDS.sleep(20L);
            }
        }

        return Files.exists(path);
    }

    /**
     * 读取进程输出，便于断言失败时诊断。
     *
     * @param process 子进程
     * @return 进程输出文本
     * @throws IOException 读取失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private String readProcessOutput(Process process) throws IOException {
        try (InputStream inputStream = process.getInputStream()) {
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        }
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

    /**
     * 在首字节后阻塞的输入流，用于并发写测试。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private static final class BlockingInputStream extends InputStream {

        private final byte[] data;
        private final CountDownLatch startedLatch;
        private final CountDownLatch resumeLatch;
        private int index;
        private boolean blocked;

        /**
         * 创建阻塞输入流。
         *
         * @param data 预置字节数组
         * @param startedLatch 已开始读取信号
         * @param resumeLatch 继续读取信号
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        private BlockingInputStream(byte[] data, CountDownLatch startedLatch, CountDownLatch resumeLatch) {
            this.data = data;
            this.startedLatch = startedLatch;
            this.resumeLatch = resumeLatch;
        }

        /**
         * 读取单个字节，并在首字节后挂起。
         *
         * @return 读取到的字节；结束时返回 -1
         * @throws IOException 阻塞等待被中断时抛出
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public int read() throws IOException {
            if (index >= data.length) {
                return -1;
            } else {
                int value = data[index++] & 0xFF;

                if (!blocked) {
                    blocked = true;
                    startedLatch.countDown();
                    awaitResume();
                } else {
                    // 首字节之后继续正常读取剩余内容。
                }

                return value;
            }
        }

        /**
         * 等待外部释放阻塞。
         *
         * @throws IOException 线程中断时抛出
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        private void awaitResume() throws IOException {
            try {
                resumeLatch.await();
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                throw new IOException("blocking input stream interrupted", error);
            }
        }
    }
}
