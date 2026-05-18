package cc.lvdaxianerplus.storeport.core;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
import org.junit.jupiter.api.Test;

/**
 * StorageProvider 默认校验能力测试。
 *
 * @author lvdaxianerplus
 * @date 2026-05-17
 */
class StorageProviderTest {

    private static final String PROVIDER_TYPE = "stub";

    /**
     * 验证默认 profile 校验实现为 no-op。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldAllowDefaultProfileValidationNoOp() {
        StorageProvider provider = new StubProvider();

        assertDoesNotThrow(() -> provider.validateProfile(null));
    }

    /**
     * 验证 provider 仍可自行覆盖 profile 校验逻辑。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldAllowProviderToOverrideProfileValidation() {
        StorageProvider provider = new ValidatingStubProvider();

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            provider.validateProfile(null)
        );

        assertEquals("profile must not be null", error.getMessage());
    }

    /**
     * 最小 stub provider，用于验证接口默认行为。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private static class StubProvider implements StorageProvider {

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
         * 当前测试不覆盖写入能力。
         *
         * @param profile 存储 profile
         * @param request 写入请求
         * @return 不返回
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public PutObjectResult put(StorageProfile profile, PutObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        /**
         * 当前测试不覆盖读取能力。
         *
         * @param profile 存储 profile
         * @param request 读取请求
         * @return 不返回
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public StoredObject get(StorageProfile profile, GetObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        /**
         * 当前测试不覆盖列表能力。
         *
         * @param profile 存储 profile
         * @param request 列表请求
         * @return 不返回
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        @Override
        public ListObjectsResult list(StorageProfile profile, ListObjectsRequest request) {
            throw new UnsupportedOperationException();
        }

        /**
         * 当前测试不覆盖删除能力。
         *
         * @param profile 存储 profile
         * @param request 删除请求
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public void delete(StorageProfile profile, DeleteObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        /**
         * 当前测试不覆盖存在性查询。
         *
         * @param profile 存储 profile
         * @param request 存在性请求
         * @return 不返回
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public boolean exists(StorageProfile profile, ExistsObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        /**
         * 当前测试不覆盖元数据查询。
         *
         * @param profile 存储 profile
         * @param request 元数据请求
         * @return 不返回
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public ObjectMetadata stat(StorageProfile profile, StatObjectRequest request) {
            throw new UnsupportedOperationException();
        }
    }

    /**
     * 带自定义校验逻辑的 stub provider。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private static final class ValidatingStubProvider extends StubProvider {

        /**
         * 自定义 profile 校验逻辑。
         *
         * @param profile 待校验 profile
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public void validateProfile(StorageProfile profile) {
            if (profile == null) {
                throw new IllegalArgumentException("profile must not be null");
            } else {
                // 保留显式 else，说明非空场景允许通过。
            }
        }
    }
}
