package cc.lvdaxianerplus.storeport.core;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.immutableStringMap;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.normalizeOptionalText;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonBlank;

import java.util.Map;

/**
 * 存储 profile，描述一次存储操作所需的目标配置。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public final class StorageProfile {

    private final String profileId;
    private final String providerType;
    private final String endpoint;
    private final String region;
    private final String bucket;
    private final Map<String, String> properties;
    private final CredentialRef credentialRef;

    /**
     * 根据构建器创建 profile。
     *
     * @param builder 构建器对象，不能为空
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    private StorageProfile(Builder builder) {
        this.profileId = normalizeOptionalText(builder.profileId);
        this.providerType = requireNonBlank(builder.providerType, "providerType");
        this.endpoint = normalizeOptionalText(builder.endpoint);
        this.region = normalizeOptionalText(builder.region);
        this.bucket = requireNonBlank(builder.bucket, "bucket");
        this.properties = immutableStringMap(builder.properties);
        this.credentialRef = builder.credentialRef;
    }

    /**
     * 创建构建器。
     *
     * @return 构建器实例
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * 获取 profile 标识。
     *
     * @return profile 标识，可能为空
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public String profileId() {
        return profileId;
    }

    /**
     * 获取 provider 类型。
     *
     * @return provider 类型，不为空白
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public String providerType() {
        return providerType;
    }

    /**
     * 获取 endpoint。
     *
     * @return endpoint，可能为空
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public String endpoint() {
        return endpoint;
    }

    /**
     * 获取 region。
     *
     * @return region，可能为空
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public String region() {
        return region;
    }

    /**
     * 获取 bucket。
     *
     * @return bucket 名称，不为空白
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public String bucket() {
        return bucket;
    }

    /**
     * 获取扩展属性。
     *
     * @return 不可变扩展属性集合
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public Map<String, String> properties() {
        return properties;
    }

    /**
     * 获取凭证引用。
     *
     * @return 凭证引用，可为空
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public CredentialRef credentialRef() {
        return credentialRef;
    }

    /**
     * profile 构建器。
     *
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public static final class Builder {
        private String profileId;
        private String providerType;
        private String endpoint;
        private String region;
        private String bucket;
        private Map<String, String> properties;
        private CredentialRef credentialRef;

        /**
         * 设置 profile 标识。
         *
         * @param profileId profile 标识，可为空
         * @return 当前构建器
         * @author lvdaxianerplus
         * @date 2026-05-16
         */
        public Builder profileId(String profileId) {
            this.profileId = profileId;
            return this;
        }

        /**
         * 设置 provider 类型。
         *
         * @param providerType provider 类型
         * @return 当前构建器
         * @author lvdaxianerplus
         * @date 2026-05-16
         */
        public Builder providerType(String providerType) {
            this.providerType = providerType;
            return this;
        }

        /**
         * 设置 endpoint。
         *
         * @param endpoint endpoint，可为空
         * @return 当前构建器
         * @author lvdaxianerplus
         * @date 2026-05-16
         */
        public Builder endpoint(String endpoint) {
            this.endpoint = endpoint;
            return this;
        }

        /**
         * 设置 region。
         *
         * @param region region，可为空
         * @return 当前构建器
         * @author lvdaxianerplus
         * @date 2026-05-16
         */
        public Builder region(String region) {
            this.region = region;
            return this;
        }

        /**
         * 设置 bucket。
         *
         * @param bucket bucket 名称
         * @return 当前构建器
         * @author lvdaxianerplus
         * @date 2026-05-16
         */
        public Builder bucket(String bucket) {
            this.bucket = bucket;
            return this;
        }

        /**
         * 设置扩展属性。
         *
         * @param properties 扩展属性，可为空
         * @return 当前构建器
         * @author lvdaxianerplus
         * @date 2026-05-16
         */
        public Builder properties(Map<String, String> properties) {
            this.properties = properties;
            return this;
        }

        /**
         * 设置凭证引用。
         *
         * @param credentialRef 凭证引用，可为空
         * @return 当前构建器
         * @author lvdaxianerplus
         * @date 2026-05-16
         */
        public Builder credentialRef(CredentialRef credentialRef) {
            this.credentialRef = credentialRef;
            return this;
        }

        /**
         * 构建 profile。
         *
         * @return profile 对象
         * @author lvdaxianerplus
         * @date 2026-05-16
         */
        public StorageProfile build() {
            return new StorageProfile(this);
        }
    }
}
