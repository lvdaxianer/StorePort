package cc.lvdaxianerplus.storeport.router;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.lvdaxianerplus.storeport.core.StorageClient;
import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProvider;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidConfigException;
import cc.lvdaxianerplus.storeport.core.model.DeleteObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ExistsObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.GetObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ObjectMetadata;
import cc.lvdaxianerplus.storeport.core.model.PutObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.PutObjectResult;
import cc.lvdaxianerplus.storeport.core.model.StatObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.StoredObject;
import cc.lvdaxianerplus.storeport.provider.localfs.LocalFileSystemStorageProvider;
import cc.lvdaxianerplus.storeport.support.basic.MapBackedStorageProfileResolver;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * RoutingStorageClient 真实模块装配集成测试。
 *
 * @author lvdaxianerplus
 * @date 2026-05-17
 */
class RoutingStorageClientIntegrationTest {

    private static final String PROFILE_ID = "local-dev";
    private static final String INVALID_PROFILE_ID = "local-broken";
    private static final String PROVIDER_TYPE = "localfs";
    private static final String BUCKET = "assets";
    private static final String ROOT_DIR_PROPERTY = "rootDir";
    private static final String OBJECT_KEY = "integration/demo.txt";
    private static final String CONTENT_TYPE_TEXT = "text/plain";
    private static final String CONTENT_HELLO = "hello-storeport";
    private static final String METADATA_SOURCE_KEY = "source";
    private static final String METADATA_SOURCE_VALUE = "integration";

    @TempDir
    Path tempDir;

    /**
     * 验证真实装配下可通过 profileId 自检并完成读写闭环。
     *
     * @throws Exception 读取对象失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldValidateAndOperateThroughIntegratedModules() throws Exception {
        Path rootDirectory = tempDir.resolve("storage-root");
        StorageClient client = createClient(createValidProfile(rootDirectory));

        client.validate(PROFILE_ID);

        PutObjectResult putResult = client.put(PROFILE_ID, createTextRequest(CONTENT_HELLO));
        ObjectMetadata metadata = client.stat(PROFILE_ID, new StatObjectRequest(OBJECT_KEY));

        assertEquals(OBJECT_KEY, putResult.objectKey());
        assertEquals(CONTENT_TYPE_TEXT, putResult.contentType());
        assertTrue(Files.isDirectory(rootDirectory));
        assertTrue(client.exists(PROFILE_ID, new ExistsObjectRequest(OBJECT_KEY)));
        assertEquals(METADATA_SOURCE_VALUE, metadata.metadata().get(METADATA_SOURCE_KEY));

        try (StoredObject object = client.get(PROFILE_ID, new GetObjectRequest(OBJECT_KEY))) {
            assertEquals(CONTENT_HELLO, new String(object.content().readAllBytes(), StandardCharsets.UTF_8));
            assertEquals(CONTENT_TYPE_TEXT, object.contentType());
        }

        client.delete(PROFILE_ID, new DeleteObjectRequest(OBJECT_KEY));

        assertTrue(!client.exists(PROFILE_ID, new ExistsObjectRequest(OBJECT_KEY)));
    }

    /**
     * 验证真实装配下会在自检阶段拒绝非法 profile。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectInvalidProfileDuringIntegratedValidation() {
        StorageClient client = createClient(createInvalidProfile());

        StorageInvalidConfigException error = assertThrows(StorageInvalidConfigException.class, () ->
            client.validate(INVALID_PROFILE_ID)
        );

        assertEquals("localfs profile requires properties.rootDir", error.getMessage());
    }

    /**
     * 构建带真实模块装配的客户端。
     *
     * @param profile 测试 profile
     * @return 集成客户端
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StorageClient createClient(StorageProfile profile) {
        StorageProvider provider = new LocalFileSystemStorageProvider();
        MapBackedStorageProfileResolver resolver = new MapBackedStorageProfileResolver(Map.of(profile.profileId(), profile));
        DefaultStorageRouter router = new DefaultStorageRouter(Map.of(PROVIDER_TYPE, provider));
        return new RoutingStorageClient(router, resolver);
    }

    /**
     * 构建有效 profile。
     *
     * @param rootDirectory 根目录
     * @return 有效 profile
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StorageProfile createValidProfile(Path rootDirectory) {
        return StorageProfile.builder()
            .profileId(PROFILE_ID)
            .providerType(PROVIDER_TYPE)
            .bucket(BUCKET)
            .properties(Map.of(ROOT_DIR_PROPERTY, rootDirectory.toString()))
            .build();
    }

    /**
     * 构建非法 profile。
     *
     * @return 非法 profile
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StorageProfile createInvalidProfile() {
        return StorageProfile.builder()
            .profileId(INVALID_PROFILE_ID)
            .providerType(PROVIDER_TYPE)
            .bucket(BUCKET)
            .properties(Map.of())
            .build();
    }

    /**
     * 构建文本写入请求。
     *
     * @param content 文本内容
     * @return 写入请求
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private PutObjectRequest createTextRequest(String content) {
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        return new PutObjectRequest(
            OBJECT_KEY,
            new ByteArrayInputStream(bytes),
            bytes.length,
            CONTENT_TYPE_TEXT,
            Map.of(METADATA_SOURCE_KEY, METADATA_SOURCE_VALUE),
            true
        );
    }
}
