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

    private String profileId;
    private String rootDir;
    private String bucket;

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
}
