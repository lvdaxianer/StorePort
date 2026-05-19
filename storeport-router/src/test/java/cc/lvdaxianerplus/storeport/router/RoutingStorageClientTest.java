package cc.lvdaxianerplus.storeport.router;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProvider;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidConfigException;
import cc.lvdaxianerplus.storeport.core.exception.StorageProfileNotFoundException;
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
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * RoutingStorageClient 测试。
 *
 * @author lvdaxianerplus
 * @date 2026-05-17
 */
class RoutingStorageClientTest {

    private static final String PROFILE_ID = "local-dev";
    private static final String PROVIDER_TYPE = "stub";
    private static final String BUCKET = "assets";
    private static final String OBJECT_KEY = "a.txt";
    private static final String CONTENT_TYPE_TEXT = "text/plain";

    /**
     * 验证可通过 profileId 完成路由。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRouteByProfileId() {
        StorageProfile profile = createProfile(PROFILE_ID, PROVIDER_TYPE);
        RoutingStorageClient client = createClient(Map.of(PROVIDER_TYPE, new StubProvider()), profileId -> {
            if (PROFILE_ID.equals(profileId)) {
                return profile;
            } else {
                throw new StorageProfileNotFoundException("profile not found: " + profileId);
            }
        });

        PutObjectResult result = client.put(PROFILE_ID, createTextRequest(OBJECT_KEY, "x", true));

        assertEquals(OBJECT_KEY, result.objectKey());
    }

    /**
     * 验证列表请求可通过 profileId 完成路由。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldListObjectsByProfileId() {
        StorageProfile profile = createProfile(PROFILE_ID, PROVIDER_TYPE);
        RoutingStorageClient client = createClient(Map.of(PROVIDER_TYPE, new StubProvider()), profileId -> profile);

        ListObjectsResult result = client.list(PROFILE_ID, new ListObjectsRequest("images/", 1, null, null, false));

        assertEquals(1, result.objects().size());
        assertEquals("images/demo.txt", result.objects().get(0).objectKey());
    }

    /**
     * 验证构造器会拒绝空 router。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNullRouter() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            new RoutingStorageClient(null, profileId -> createProfile(PROFILE_ID, PROVIDER_TYPE))
        );

        assertEquals("router must not be null", error.getMessage());
    }

    /**
     * 验证构造器会拒绝空 profileResolver。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNullProfileResolver() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            new RoutingStorageClient(new DefaultStorageRouter(Map.of(PROVIDER_TYPE, new StubProvider())), null)
        );

        assertEquals("profileResolver must not be null", error.getMessage());
    }

    /**
     * 验证未知 providerType 会抛出配置异常。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectUnknownProviderType() {
        StorageProfile profile = createProfile("broken", "missing");
        RoutingStorageClient client = createClient(Map.of(), profileId -> profile);

        assertThrows(StorageInvalidConfigException.class, () ->
            client.exists(profile, new ExistsObjectRequest(OBJECT_KEY))
        );
    }

    /**
     * 验证显式 profile 为空时会优先触发参数校验。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNullProfileBeforeRoutingProvider() {
        RoutingStorageClient client = createClient(
            Map.of(PROVIDER_TYPE, new StubProvider()),
            profileId -> createProfile(PROFILE_ID, PROVIDER_TYPE)
        );

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            client.exists((StorageProfile) null, new ExistsObjectRequest(OBJECT_KEY))
        );

        assertEquals("profile must not be null", error.getMessage());
    }

    /**
     * 验证空请求会优先触发参数校验而非路由异常。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNullRequestBeforeRoutingProvider() {
        StorageProfile profile = createProfile("broken", "missing");
        RoutingStorageClient client = createClient(Map.of(), profileId -> profile);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            client.exists(profile, null)
        );

        assertEquals("request must not be null", error.getMessage());
    }

    /**
     * 验证空白 profileId 会被拒绝。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectBlankProfileId() {
        RoutingStorageClient client = createClient(
            Map.of(PROVIDER_TYPE, new StubProvider()),
            profileId -> createProfile(PROFILE_ID, PROVIDER_TYPE)
        );

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            client.exists(" ", new ExistsObjectRequest(OBJECT_KEY))
        );

        assertEquals("profileId must not be blank", error.getMessage());
    }

    /**
     * 验证 profileId 路径上的空请求会优先触发参数校验。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNullRequestBeforeResolvingProfileId() {
        RoutingStorageClient client = createClient(
            Map.of(PROVIDER_TYPE, new StubProvider()),
            profileId -> {
                throw new StorageProfileNotFoundException("profile not found: " + profileId);
            }
        );

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            client.exists(PROFILE_ID, null)
        );

        assertEquals("request must not be null", error.getMessage());
    }

    /**
     * 验证 profile 解析失败会原样向上抛出。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldPropagateProfileNotFoundWhenResolvingProfileId() {
        RoutingStorageClient client = createClient(
            Map.of(PROVIDER_TYPE, new StubProvider()),
            profileId -> {
                throw new StorageProfileNotFoundException("profile not found: " + profileId);
            }
        );

        StorageProfileNotFoundException error = assertThrows(StorageProfileNotFoundException.class, () ->
            client.put("missing", createTextRequest(OBJECT_KEY, "x", true))
        );

        assertEquals("profile not found: missing", error.getMessage());
    }

    /**
     * 验证 profileResolver 返回空值时会转换为领域异常。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNullProfileResolvedFromProfileId() {
        RoutingStorageClient client = createClient(
            Map.of(PROVIDER_TYPE, new StubProvider()),
            profileId -> null
        );

        StorageProfileNotFoundException error = assertThrows(StorageProfileNotFoundException.class, () ->
            client.exists(PROFILE_ID, new ExistsObjectRequest(OBJECT_KEY))
        );

        assertEquals("profile not found: " + PROFILE_ID, error.getMessage());
    }

    /**
     * 验证可使用显式 profile 触发 provider 自检。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldValidateExplicitProfile() {
        StorageProfile profile = createProfile(PROFILE_ID, PROVIDER_TYPE);
        StubProvider provider = new StubProvider();
        RoutingStorageClient client = createClient(Map.of(PROVIDER_TYPE, provider), profileId -> profile);

        client.validate(profile);

        assertTrue(provider.validated);
        assertEquals(PROFILE_ID, provider.validatedProfile.profileId());
    }

    /**
     * 验证可使用 profileId 解析后触发 provider 自检。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldValidateResolvedProfileId() {
        StorageProfile profile = createProfile(PROFILE_ID, PROVIDER_TYPE);
        StubProvider provider = new StubProvider();
        RoutingStorageClient client = createClient(
            Map.of(PROVIDER_TYPE, provider),
            profileId -> {
                if (PROFILE_ID.equals(profileId)) {
                    return profile;
                } else {
                    return null;
                }
            }
        );

        client.validate(PROFILE_ID);

        assertTrue(provider.validated);
        assertEquals(PROFILE_ID, provider.validatedProfile.profileId());
    }

    /**
     * 验证显式自检入口会拒绝空 profile。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNullProfileWhenValidating() {
        RoutingStorageClient client = createClient(
            Map.of(PROVIDER_TYPE, new StubProvider()),
            profileId -> createProfile(PROFILE_ID, PROVIDER_TYPE)
        );

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            client.validate((StorageProfile) null)
        );

        assertEquals("profile must not be null", error.getMessage());
    }

    /**
     * 验证显式自检入口会拒绝空白 profileId。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectBlankProfileIdWhenValidating() {
        RoutingStorageClient client = createClient(
            Map.of(PROVIDER_TYPE, new StubProvider()),
            profileId -> createProfile(PROFILE_ID, PROVIDER_TYPE)
        );

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            client.validate(" ")
        );

        assertEquals("profileId must not be blank", error.getMessage());
    }

    /**
     * 构建测试 profile。
     *
     * @param profileId profile 标识
     * @param providerType provider 类型
     * @return 测试 profile
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StorageProfile createProfile(String profileId, String providerType) {
        return StorageProfile.builder()
            .profileId(profileId)
            .providerType(providerType)
            .bucket(BUCKET)
            .build();
    }

    /**
     * 构建文本写入请求。
     *
     * @param objectKey 对象键
     * @param content 文本内容
     * @param overwrite 是否允许覆盖
     * @return 写入请求
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private PutObjectRequest createTextRequest(String objectKey, String content, boolean overwrite) {
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        return new PutObjectRequest(
            objectKey,
            new ByteArrayInputStream(bytes),
            bytes.length,
            CONTENT_TYPE_TEXT,
            Map.of(),
            overwrite
        );
    }

    /**
     * 构建路由客户端。
     *
     * @param providers provider 注册表
     * @param profileResolver profile 解析器
     * @return 路由客户端
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private RoutingStorageClient createClient(
        Map<String, StorageProvider> providers,
        cc.lvdaxianerplus.storeport.core.StorageProfileResolver profileResolver
    ) {
        return new RoutingStorageClient(new DefaultStorageRouter(providers), profileResolver);
    }

    /**
     * 路由测试使用的 stub provider。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private static final class StubProvider implements StorageProvider {
        private boolean validated;
        private StorageProfile validatedProfile;

        /**
         * 返回 provider 类型。
         *
         * @return provider 类型
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public String getProviderType() {
            return PROVIDER_TYPE;
        }

        /**
         * 记录客户端触发的 profile 校验调用。
         *
         * @param profile 待校验 profile
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public void validateProfile(StorageProfile profile) {
            this.validated = true;
            this.validatedProfile = profile;
        }

        /**
         * 返回基于请求的写入结果。
         *
         * @param profile 存储 profile
         * @param request 写入请求
         * @return 写入结果
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public PutObjectResult put(StorageProfile profile, PutObjectRequest request) {
            return new PutObjectResult(request.objectKey(), null, request.contentLength(), request.contentType());
        }

        /**
         * 当前测试不覆盖读取路径。
         *
         * @param profile 存储 profile
         * @param request 读取请求
         * @return 不返回结果
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public StoredObject get(StorageProfile profile, GetObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        /**
         * 返回固定对象列表。
         *
         * @param profile 存储 profile
         * @param request 列表请求
         * @return 固定列表结果
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        @Override
        public ListObjectsResult list(StorageProfile profile, ListObjectsRequest request) {
            return new ListObjectsResult(java.util.List.of(
                new ObjectMetadata("images/demo.txt", 5L, CONTENT_TYPE_TEXT, "etag-1", Instant.parse("2026-05-18T00:00:00Z"), Map.of())
            ), java.util.List.of(), null, false);
        }

        /**
         * 删除接口在当前测试中不做处理。
         *
         * @param profile 存储 profile
         * @param request 删除请求
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public void delete(StorageProfile profile, DeleteObjectRequest request) {
        }

        /**
         * 存在性检查固定返回 false。
         *
         * @param profile 存储 profile
         * @param request 存在性请求
         * @return 固定 false
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public boolean exists(StorageProfile profile, ExistsObjectRequest request) {
            return false;
        }

        /**
         * 当前测试不覆盖元数据路径。
         *
         * @param profile 存储 profile
         * @param request 元数据请求
         * @return 不返回结果
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public ObjectMetadata stat(StorageProfile profile, StatObjectRequest request) {
            throw new UnsupportedOperationException();
        }
    }
}
