package cc.lvdaxianerplus.storeport.router;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * BatchStorageProfileValidator 测试。
 *
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
class BatchStorageProfileValidatorTest {

    private static final String PROVIDER_TYPE = "stub";

    /**
     * 验证可按注册表顺序批量校验全部 profile。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldValidateAllProfilesInRegistryOrder() {
        RecordingProvider provider = new RecordingProvider();
        StorageRouter router = new DefaultStorageRouter(Map.of(PROVIDER_TYPE, provider));
        BatchStorageProfileValidator validator = new BatchStorageProfileValidator(router);
        Map<String, StorageProfile> profiles = new LinkedHashMap<>();

        profiles.put("first", createProfile("first"));
        profiles.put("second", createProfile("second"));

        validator.validateAll(profiles);

        assertEquals(List.of("first", "second"), provider.validatedProfileIds());
    }

    /**
     * 验证批量校验遇到非法 profile 时会立即失败。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldFailFastWhenAnyProfileIsInvalid() {
        RecordingProvider provider = new RecordingProvider("broken");
        StorageRouter router = new DefaultStorageRouter(Map.of(PROVIDER_TYPE, provider));
        BatchStorageProfileValidator validator = new BatchStorageProfileValidator(router);
        Map<String, StorageProfile> profiles = new LinkedHashMap<>();

        profiles.put("first", createProfile("first"));
        profiles.put("broken", createProfile("broken"));
        profiles.put("skipped", createProfile("skipped"));

        StorageInvalidConfigException error = assertThrows(StorageInvalidConfigException.class, () ->
            validator.validateAll(profiles)
        );

        assertEquals("invalid profile: broken", error.getMessage());
        assertEquals(List.of("first", "broken"), provider.validatedProfileIds());
    }

    /**
     * 验证构造器会拒绝空 router。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldRejectNullRouter() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            new BatchStorageProfileValidator(null)
        );

        assertEquals("router must not be null", error.getMessage());
    }

    /**
     * 验证批量校验入口会拒绝空注册表。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldRejectNullProfiles() {
        BatchStorageProfileValidator validator = new BatchStorageProfileValidator(
            new DefaultStorageRouter(Map.of(PROVIDER_TYPE, new RecordingProvider()))
        );

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            validator.validateAll(null)
        );

        assertEquals("profiles must not be null", error.getMessage());
    }

    /**
     * 验证可汇总批量校验结果而不是立即抛错。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldCollectValidationResultsWithoutThrowing() {
        RecordingProvider provider = new RecordingProvider("broken");
        StorageRouter router = new DefaultStorageRouter(Map.of(PROVIDER_TYPE, provider));
        BatchStorageProfileValidator validator = new BatchStorageProfileValidator(router);
        Map<String, StorageProfile> profiles = new LinkedHashMap<>();

        profiles.put("first", createProfile("first"));
        profiles.put("broken", createProfile("broken"));
        profiles.put("last", createProfile("last"));

        BatchValidationReport report = validator.collectAll(profiles);

        assertTrue(report.hasFailures());
        assertTrue(!report.isAllValid());
        assertEquals(3, report.totalCount());
        assertEquals(2, report.successCount());
        assertEquals(1, report.failureCount());
        assertEquals(List.of("first", "last"), report.validProfileIds());
        assertEquals(List.of("broken"), report.invalidProfileIds());
        assertEquals("StorageInvalidConfigException", report.failures().get("broken").errorType());
        assertEquals("invalid profile: broken", report.failures().get("broken").message());
        assertEquals(List.of("first", "broken", "last"), provider.validatedProfileIds());
    }

    /**
     * 验证汇总入口会拒绝空注册表。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldRejectNullProfilesWhenCollecting() {
        BatchStorageProfileValidator validator = new BatchStorageProfileValidator(
            new DefaultStorageRouter(Map.of(PROVIDER_TYPE, new RecordingProvider()))
        );

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            validator.collectAll(null)
        );

        assertEquals("profiles must not be null", error.getMessage());
    }

    /**
     * 构建测试 profile。
     *
     * @param profileId profile 标识
     * @return 测试 profile
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private StorageProfile createProfile(String profileId) {
        return StorageProfile.builder()
            .profileId(profileId)
            .providerType(PROVIDER_TYPE)
            .bucket("assets")
            .build();
    }

    /**
     * 记录批量校验顺序的测试 provider。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private static final class RecordingProvider implements StorageProvider {

        private final List<String> validatedProfileIds = new ArrayList<>();
        private final String invalidProfileId;

        /**
         * 创建默认记录 provider。
         *
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        private RecordingProvider() {
            this(null);
        }

        /**
         * 创建带非法 profile 标记的记录 provider。
         *
         * @param invalidProfileId 需要失败的 profile 标识
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        private RecordingProvider(String invalidProfileId) {
            this.invalidProfileId = invalidProfileId;
        }

        /**
         * 返回 provider 类型。
         *
         * @return provider 类型
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        @Override
        public String getProviderType() {
            return PROVIDER_TYPE;
        }

        /**
         * 记录被校验的 profile 顺序。
         *
         * @param profile 待校验 profile
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        @Override
        public void validateProfile(StorageProfile profile) {
            validatedProfileIds.add(profile.profileId());

            if (profile.profileId().equals(invalidProfileId)) {
                throw new StorageInvalidConfigException("invalid profile: " + invalidProfileId);
            } else {
                // 非目标 profile 直接通过，保持 fail-fast 断言可观测。
            }
        }

        /**
         * 返回已校验 profile 顺序。
         *
         * @return profile 标识顺序
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        private List<String> validatedProfileIds() {
            return List.copyOf(validatedProfileIds);
        }

        /**
         * 当前测试不覆盖写入能力。
         *
         * @param profile 存储 profile
         * @param request 写入请求
         * @return 不返回
         * @author lvdaxianerplus
         * @date 2026-05-18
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
         * @date 2026-05-18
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
         * @date 2026-05-18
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
         * @date 2026-05-18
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
         * @date 2026-05-18
         */
        @Override
        public ObjectMetadata stat(StorageProfile profile, StatObjectRequest request) {
            throw new UnsupportedOperationException();
        }
    }
}
