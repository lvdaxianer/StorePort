package cc.lvdaxianerplus.storeport.core;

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
        this.profileId = normalize(builder.profileId);
        this.providerType = requireNonBlank(builder.providerType, "providerType");
        this.endpoint = normalize(builder.endpoint);
        this.region = normalize(builder.region);
        this.bucket = requireNonBlank(builder.bucket, "bucket");
        this.properties = builder.properties == null ? Map.of() : Map.copyOf(builder.properties);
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

    /**
     * 校验必填字符串字段。
     *
     * @param value 字段值
     * @param field 字段名
     * @return 校验通过后的字段值
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    private static String requireNonBlank(String value, String field) {
        // 校验核心字段不能为空白，避免生成不可用 profile
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        } else {
            return value;
        }
    }

    /**
     * 规范化可选字符串字段。
     *
     * @param value 输入值
     * @return 去除空白后保留原值，空值返回 null
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    private static String normalize(String value) {
        // 对可选字段做空白归一化，减少后续分支判断复杂度
        if (value == null || value.isBlank()) {
            return null;
        } else {
            return value;
        }
    }
}
