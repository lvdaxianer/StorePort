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

    /**
     * 构建共享契约上下文。
     *
     * @return 契约上下文
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Override
    protected StorageProviderContractContext context() {
        return new LocalContractContext(createValidProfile(), createInvalidProfile());
    }

    /**
     * 构建有效 profile。
     *
     * @return 有效 profile
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StorageProfile createValidProfile() {
        return StorageProfile.builder()
            .profileId(VALID_PROFILE_ID)
            .providerType(PROVIDER_TYPE)
            .bucket(BUCKET)
            .properties(Map.of(ROOT_DIR_PROPERTY, tempDir.toString()))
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
     * LocalFs 契约测试上下文实现。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private static final class LocalContractContext implements StorageProviderContractContext {

        private final StorageProfile validProfile;
        private final StorageProfile invalidProfile;

        /**
         * 创建上下文对象。
         *
         * @param validProfile 有效 profile
         * @param invalidProfile 非法 profile
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        private LocalContractContext(StorageProfile validProfile, StorageProfile invalidProfile) {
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
            return new LocalFileSystemStorageProvider();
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
