package cc.lvdaxianerplus.storeport.provider.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.exception.StorageConflictException;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidConfigException;
import cc.lvdaxianerplus.storeport.core.model.ExistsObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ListObjectsRequest;
import cc.lvdaxianerplus.storeport.core.model.ListObjectsResult;
import cc.lvdaxianerplus.storeport.core.model.PutObjectRequest;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * InMemoryStorageProvider 测试。
 *
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
class InMemoryStorageProviderTest {

    private static final String PROVIDER_TYPE = "memory";
    private static final String BUCKET = "assets";
    private static final String NAMESPACE_PROPERTY = "namespace";
    private static final String OBJECT_KEY = "demo/file.txt";

    /**
     * 验证显式校验会拒绝缺失 namespace 的 profile。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldRejectMissingNamespaceWhenValidatingProfile() {
        InMemoryStorageProvider provider = new InMemoryStorageProvider();

        StorageInvalidConfigException error = assertThrows(StorageInvalidConfigException.class, () ->
            provider.validateProfile(createProfile("bad", Map.of()))
        );

        assertEquals("memory profile requires properties.namespace", error.getMessage());
    }

    /**
     * 验证禁止覆盖时会抛出冲突异常。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldRejectOverwriteWhenDisabled() {
        InMemoryStorageProvider provider = new InMemoryStorageProvider();
        StorageProfile profile = createProfile("memory-a", Map.of(NAMESPACE_PROPERTY, "space-a"));

        provider.put(profile, createTextRequest("first", true));

        StorageConflictException error = assertThrows(StorageConflictException.class, () ->
            provider.put(profile, createTextRequest("second", false))
        );

        assertEquals("object already exists: " + OBJECT_KEY, error.getMessage());
    }

    /**
     * 验证不同 namespace 下的同名对象彼此隔离。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldIsolateObjectsAcrossNamespaces() {
        InMemoryStorageProvider provider = new InMemoryStorageProvider();
        StorageProfile firstProfile = createProfile("memory-a", Map.of(NAMESPACE_PROPERTY, "space-a"));
        StorageProfile secondProfile = createProfile("memory-b", Map.of(NAMESPACE_PROPERTY, "space-b"));

        provider.put(firstProfile, createTextRequest("first", true));

        assertTrue(provider.exists(firstProfile, new ExistsObjectRequest(OBJECT_KEY)));
        assertFalse(provider.exists(secondProfile, new ExistsObjectRequest(OBJECT_KEY)));
    }

    /**
     * 验证可按 prefix 和 limit 列出对象。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldListObjectsByPrefixAndLimit() {
        InMemoryStorageProvider provider = new InMemoryStorageProvider();
        StorageProfile profile = createProfile("memory-a", Map.of(NAMESPACE_PROPERTY, "space-a"));

        provider.put(profile, createRequest("images/a.txt", "A", true));
        provider.put(profile, createRequest("images/b.txt", "B", true));
        provider.put(profile, createRequest("docs/readme.txt", "C", true));

        ListObjectsResult result = provider.list(profile, new ListObjectsRequest("images/", 1));

        assertEquals(1, result.objects().size());
        assertEquals("images/a.txt", result.objects().get(0).objectKey());
    }

    /**
     * 构建测试 profile。
     *
     * @param profileId profile 标识
     * @param properties profile 属性
     * @return 测试 profile
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private StorageProfile createProfile(String profileId, Map<String, String> properties) {
        return StorageProfile.builder()
            .profileId(profileId)
            .providerType(PROVIDER_TYPE)
            .bucket(BUCKET)
            .properties(properties)
            .build();
    }

    /**
     * 构建文本写入请求。
     *
     * @param content 文本内容
     * @param overwrite 是否允许覆盖
     * @return 写入请求
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private PutObjectRequest createTextRequest(String content, boolean overwrite) {
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        return new PutObjectRequest(
            OBJECT_KEY,
            new ByteArrayInputStream(bytes),
            bytes.length,
            "text/plain",
            Map.of(),
            overwrite
        );
    }

    /**
     * 构建指定对象键的文本写入请求。
     *
     * @param objectKey 对象键
     * @param content 文本内容
     * @param overwrite 是否允许覆盖
     * @return 写入请求
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private PutObjectRequest createRequest(String objectKey, String content, boolean overwrite) {
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        return new PutObjectRequest(
            objectKey,
            new ByteArrayInputStream(bytes),
            bytes.length,
            "text/plain",
            Map.of(),
            overwrite
        );
    }
}
