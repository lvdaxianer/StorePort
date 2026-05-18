package cc.lvdaxianerplus.storeport.router;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProvider;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidConfigException;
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
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * DefaultStorageRouter 测试。
 *
 * @author lvdaxianerplus
 * @date 2026-05-17
 */
class DefaultStorageRouterTest {

    private static final String PROVIDER_TYPE = "localfs";

    /**
     * 验证构造器会拒绝空 provider 映射。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNullProviders() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            new DefaultStorageRouter(null)
        );

        assertEquals("providers must not be null", error.getMessage());
    }

    /**
     * 验证路由时会拒绝空 profile。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNullProfile() {
        DefaultStorageRouter router = new DefaultStorageRouter(Map.of(PROVIDER_TYPE, new StubProvider(PROVIDER_TYPE)));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> router.route(null));

        assertEquals("profile must not be null", error.getMessage());
    }

    /**
     * 验证存在已注册 provider 时会返回原实例。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldReturnRegisteredProvider() {
        StorageProvider provider = new StubProvider(PROVIDER_TYPE);
        DefaultStorageRouter router = new DefaultStorageRouter(Map.of(PROVIDER_TYPE, provider));

        StorageProvider routedProvider = router.route(createProfile(PROVIDER_TYPE));

        assertSame(provider, routedProvider);
    }

    /**
     * 验证未注册 providerType 时会抛出配置异常。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectUnknownProviderType() {
        DefaultStorageRouter router = new DefaultStorageRouter(Map.of(PROVIDER_TYPE, new StubProvider(PROVIDER_TYPE)));

        StorageInvalidConfigException error = assertThrows(StorageInvalidConfigException.class, () ->
            router.route(createProfile("missing"))
        );

        assertEquals("no provider registered for type: missing", error.getMessage());
    }

    /**
     * 验证路由器可统一触发 provider 的 profile 校验。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldValidateProfileByRoutedProvider() {
        StubProvider provider = new StubProvider(PROVIDER_TYPE);
        DefaultStorageRouter router = new DefaultStorageRouter(Map.of(PROVIDER_TYPE, provider));
        StorageProfile profile = createProfile(PROVIDER_TYPE);

        router.validate(profile);

        assertTrue(provider.validated);
        assertSame(profile, provider.validatedProfile);
    }

    /**
     * 验证显式校验入口会拒绝空 profile。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNullProfileWhenValidating() {
        DefaultStorageRouter router = new DefaultStorageRouter(Map.of(PROVIDER_TYPE, new StubProvider(PROVIDER_TYPE)));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> router.validate(null));

        assertEquals("profile must not be null", error.getMessage());
    }

    /**
     * 构造测试 profile。
     *
     * @param providerType provider 类型
     * @return 测试 profile
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StorageProfile createProfile(String providerType) {
        return StorageProfile.builder()
            .profileId("local-dev")
            .providerType(providerType)
            .bucket("assets")
            .build();
    }

    /**
     * 最小测试 provider，实现路由测试所需契约。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private static final class StubProvider implements StorageProvider {

        private final String providerType;
        private boolean validated;
        private StorageProfile validatedProfile;

        /**
         * 创建测试 provider。
         *
         * @param providerType provider 类型
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        private StubProvider(String providerType) {
            this.providerType = providerType;
        }

        /**
         * 返回 provider 类型标识。
         *
         * @return provider 类型
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public String getProviderType() {
            return providerType;
        }

        /**
         * 记录路由器触发的 profile 校验调用。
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
         * 测试 stub 不支持写入操作。
         *
         * @param profile 存储 profile
         * @param request 写入请求
         * @return 永不返回
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public PutObjectResult put(StorageProfile profile, PutObjectRequest request) {
            throw new UnsupportedOperationException("not used in router tests");
        }

        /**
         * 测试 stub 不支持读取操作。
         *
         * @param profile 存储 profile
         * @param request 读取请求
         * @return 永不返回
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public StoredObject get(StorageProfile profile, GetObjectRequest request) {
            throw new UnsupportedOperationException("not used in router tests");
        }

        /**
         * 测试 stub 不支持列表操作。
         *
         * @param profile 存储 profile
         * @param request 列表请求
         * @return 永不返回
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        @Override
        public ListObjectsResult list(StorageProfile profile, ListObjectsRequest request) {
            throw new UnsupportedOperationException("not used in router tests");
        }

        /**
         * 测试 stub 不支持删除操作。
         *
         * @param profile 存储 profile
         * @param request 删除请求
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public void delete(StorageProfile profile, DeleteObjectRequest request) {
            throw new UnsupportedOperationException("not used in router tests");
        }

        /**
         * 测试 stub 不支持存在性查询。
         *
         * @param profile 存储 profile
         * @param request 存在性请求
         * @return 永不返回
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public boolean exists(StorageProfile profile, ExistsObjectRequest request) {
            throw new UnsupportedOperationException("not used in router tests");
        }

        /**
         * 测试 stub 不支持元数据查询。
         *
         * @param profile 存储 profile
         * @param request 元数据请求
         * @return 永不返回
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public ObjectMetadata stat(StorageProfile profile, StatObjectRequest request) {
            throw new UnsupportedOperationException("not used in router tests");
        }
    }
}
