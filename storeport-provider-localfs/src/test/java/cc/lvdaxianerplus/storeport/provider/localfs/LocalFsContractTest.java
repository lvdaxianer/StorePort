package cc.lvdaxianerplus.storeport.provider.localfs;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProvider;
import cc.lvdaxianerplus.storeport.testing.StorageProviderContract;
import cc.lvdaxianerplus.storeport.testing.StorageProviderContractContext;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.io.TempDir;

/**
 * LocalFs provider 共享契约测试。
 *
 * @author lvdaxianerplus
 * @date 2026-05-17
 */
class LocalFsContractTest extends StorageProviderContract {

    private static final String VALID_PROFILE_ID = "local-valid";
    private static final String INVALID_PROFILE_ID = "local-invalid";
    private static final String PROVIDER_TYPE = "localfs";
    private static final String BUCKET = "assets";
    private static final String ROOT_DIR_PROPERTY = "rootDir";
    private static final String KEY_PREFIX = "contract";

    @TempDir
    Path tempDir;

    private final StorageProvider provider = new LocalFileSystemStorageProvider();

    /**
     * 构建共享契约上下文。
     *
     * @return 契约上下文
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Override
    protected StorageProviderContractContext context() {
        return new LocalContractContext(provider, createValidProfile(), createInvalidProfile());
    }

    /**
     * 构建有效 profile。
     *
     * @return 有效 profile
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StorageProfile createValidProfile() {
        return createProfile(VALID_PROFILE_ID, Map.of(ROOT_DIR_PROPERTY, tempDir.toString()));
    }

    /**
     * 构建非法 profile。
     *
     * @return 非法 profile
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StorageProfile createInvalidProfile() {
        return createProfile(INVALID_PROFILE_ID, Map.of());
    }

    /**
     * 按给定属性构建 profile。
     *
     * @param profileId profile 标识
     * @param properties profile 属性
     * @return profile 对象
     * @author lvdaxianerplus
     * @date 2026-05-17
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
     * LocalFs 契约测试上下文实现。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private static final class LocalContractContext implements StorageProviderContractContext {

        private final StorageProvider provider;
        private final StorageProfile validProfile;
        private final StorageProfile invalidProfile;

        /**
         * 创建上下文对象。
         *
         * @param provider 被测 provider
         * @param validProfile 有效 profile
         * @param invalidProfile 非法 profile
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        private LocalContractContext(StorageProvider provider, StorageProfile validProfile, StorageProfile invalidProfile) {
            this.provider = provider;
            this.validProfile = validProfile;
            this.invalidProfile = invalidProfile;
        }

        /**
         * 获取被测 provider。
         *
         * @return 被测 provider
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public StorageProvider provider() {
            return provider;
        }

        /**
         * 获取有效 profile。
         *
         * @return 有效 profile
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public StorageProfile validProfile() {
            return validProfile;
        }

        /**
         * 获取非法 profile。
         *
         * @return 非法 profile
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public StorageProfile invalidProfile() {
            return invalidProfile;
        }

        /**
         * 获取契约测试键前缀。
         *
         * @return 键前缀
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public String keyPrefix() {
            return KEY_PREFIX;
        }
    }
}
