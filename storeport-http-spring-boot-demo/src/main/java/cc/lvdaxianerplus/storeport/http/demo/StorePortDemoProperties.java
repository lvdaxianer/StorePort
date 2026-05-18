package cc.lvdaxianerplus.storeport.http.demo;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonBlank;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * StorePort demo 应用配置属性。
 *
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
@ConfigurationProperties(prefix = "storeport.demo")
public class StorePortDemoProperties {

    private static final String DEFAULT_BOOTSTRAP_OBJECT_KEY = "images/logo.txt";
    private static final String DEFAULT_BOOTSTRAP_CONTENT = "hello-storeport-demo";
    private static final String DEFAULT_BOOTSTRAP_CONTENT_TYPE = "text/plain";

    private String profileId;
    private String rootDir;
    private String bucket;
    private boolean bootstrapEnabled = true;
    private String bootstrapObjectKey = DEFAULT_BOOTSTRAP_OBJECT_KEY;
    private String bootstrapContent = DEFAULT_BOOTSTRAP_CONTENT;
    private String bootstrapContentType = DEFAULT_BOOTSTRAP_CONTENT_TYPE;

    /**
     * 获取 profileId。
     *
     * @return profileId
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public String getProfileId() {
        return profileId;
    }

    /**
     * 设置 profileId。
     *
     * @param profileId profileId
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public void setProfileId(String profileId) {
        this.profileId = requireNonBlank(profileId, "storeport.demo.profileId");
    }

    /**
     * 获取 rootDir。
     *
     * @return rootDir
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public String getRootDir() {
        return rootDir;
    }

    /**
     * 设置 rootDir。
     *
     * @param rootDir rootDir
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public void setRootDir(String rootDir) {
        this.rootDir = requireNonBlank(rootDir, "storeport.demo.rootDir");
    }

    /**
     * 获取 bucket。
     *
     * @return bucket
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public String getBucket() {
        return bucket;
    }

    /**
     * 设置 bucket。
     *
     * @param bucket bucket
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public void setBucket(String bucket) {
        this.bucket = requireNonBlank(bucket, "storeport.demo.bucket");
    }

    /**
     * 判断是否启用 demo 资源预置。
     *
     * @return true 表示启用，false 表示禁用
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public boolean isBootstrapEnabled() {
        return bootstrapEnabled;
    }

    /**
     * 设置是否启用 demo 资源预置。
     *
     * @param bootstrapEnabled 是否启用
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public void setBootstrapEnabled(boolean bootstrapEnabled) {
        this.bootstrapEnabled = bootstrapEnabled;
    }

    /**
     * 获取预置对象键。
     *
     * @return 预置对象键
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public String getBootstrapObjectKey() {
        return bootstrapObjectKey;
    }

    /**
     * 设置预置对象键。
     *
     * @param bootstrapObjectKey 预置对象键
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public void setBootstrapObjectKey(String bootstrapObjectKey) {
        this.bootstrapObjectKey = requireNonBlank(bootstrapObjectKey, "storeport.demo.bootstrapObjectKey");
    }

    /**
     * 获取预置对象内容。
     *
     * @return 预置对象内容
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public String getBootstrapContent() {
        return bootstrapContent;
    }

    /**
     * 设置预置对象内容。
     *
     * @param bootstrapContent 预置对象内容
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public void setBootstrapContent(String bootstrapContent) {
        this.bootstrapContent = requireNonBlank(bootstrapContent, "storeport.demo.bootstrapContent");
    }

    /**
     * 获取预置对象内容类型。
     *
     * @return 预置对象内容类型
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public String getBootstrapContentType() {
        return bootstrapContentType;
    }

    /**
     * 设置预置对象内容类型。
     *
     * @param bootstrapContentType 预置对象内容类型
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public void setBootstrapContentType(String bootstrapContentType) {
        this.bootstrapContentType = requireNonBlank(bootstrapContentType, "storeport.demo.bootstrapContentType");
    }
}
