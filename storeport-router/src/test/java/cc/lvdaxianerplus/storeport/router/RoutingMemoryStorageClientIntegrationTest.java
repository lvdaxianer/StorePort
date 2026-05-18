package cc.lvdaxianerplus.storeport.router;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.lvdaxianerplus.storeport.core.StorageClient;
import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProvider;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidConfigException;
import cc.lvdaxianerplus.storeport.core.model.DeleteObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ExistsObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.GetObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.PutObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.StoredObject;
import cc.lvdaxianerplus.storeport.provider.memory.InMemoryStorageProvider;
import cc.lvdaxianerplus.storeport.support.basic.MapBackedStorageProfileResolver;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * RoutingStorageClient + memory provider 真实装配集成测试。
 *
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
class RoutingMemoryStorageClientIntegrationTest {

    private static final String PROFILE_ID = "memory-dev";
    private static final String INVALID_PROFILE_ID = "memory-bad";
    private static final String PROVIDER_TYPE = "memory";
    private static final String BUCKET = "assets";
    private static final String NAMESPACE_PROPERTY = "namespace";
    private static final String OBJECT_KEY = "integration/memory.txt";

    /**
     * 验证真实装配下可通过 profileId 校验并完成 memory 读写闭环。
     *
     * @throws Exception 读取对象失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldValidateAndOperateThroughMemoryModules() throws Exception {
        StorageProfile profile = createProfile(PROFILE_ID, Map.of(NAMESPACE_PROPERTY, "memory-space"));
        StorageClient client = createClient(profile);

        client.validate(PROFILE_ID);
        client.put(PROFILE_ID, createTextRequest("hello-memory"));

        assertTrue(client.exists(PROFILE_ID, new ExistsObjectRequest(OBJECT_KEY)));

        try (StoredObject object = client.get(PROFILE_ID, new GetObjectRequest(OBJECT_KEY))) {
            assertEquals("hello-memory", new String(object.content().readAllBytes(), StandardCharsets.UTF_8));
            assertEquals("text/plain", object.contentType());
        }

        client.delete(PROFILE_ID, new DeleteObjectRequest(OBJECT_KEY));

        assertFalse(client.exists(PROFILE_ID, new ExistsObjectRequest(OBJECT_KEY)));
    }

    /**
     * 验证真实装配下会拒绝缺失 namespace 的 memory profile。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldRejectInvalidMemoryProfileDuringValidation() {
        StorageClient client = createClient(createProfile(INVALID_PROFILE_ID, Map.of()));

        StorageInvalidConfigException error = assertThrows(StorageInvalidConfigException.class, () ->
            client.validate(INVALID_PROFILE_ID)
        );

        assertEquals("memory profile requires properties.namespace", error.getMessage());
    }

    /**
     * 构建带真实模块装配的客户端。
     *
     * @param profile 测试 profile
     * @return 集成客户端
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private StorageClient createClient(StorageProfile profile) {
        StorageProvider provider = new InMemoryStorageProvider();
        MapBackedStorageProfileResolver resolver = new MapBackedStorageProfileResolver(Map.of(profile.profileId(), profile));
        DefaultStorageRouter router = new DefaultStorageRouter(Map.of(PROVIDER_TYPE, provider));
        return new RoutingStorageClient(router, resolver);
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
     * @return 写入请求
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private PutObjectRequest createTextRequest(String content) {
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        return new PutObjectRequest(
            OBJECT_KEY,
            new ByteArrayInputStream(bytes),
            bytes.length,
            "text/plain",
            Map.of("source", "memory-integration"),
            true
        );
    }
}
