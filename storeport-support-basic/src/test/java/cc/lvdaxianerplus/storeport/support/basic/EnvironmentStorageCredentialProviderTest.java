package cc.lvdaxianerplus.storeport.support.basic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import cc.lvdaxianerplus.storeport.core.CredentialRef;
import cc.lvdaxianerplus.storeport.core.StorageCredentials;
import cc.lvdaxianerplus.storeport.core.exception.StorageCredentialException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * EnvironmentStorageCredentialProvider 测试。
 *
 * @author lvdaxianerplus
 * @date 2026-05-17
 */
class EnvironmentStorageCredentialProviderTest {

    private static final String CREDENTIAL_TYPE = "env";
    private static final String CREDENTIAL_VALUE = "localfs-dev";

    /**
     * 验证可按环境变量解析凭证。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldResolveCredentialFromEnvironmentVariables() {
        EnvironmentStorageCredentialProvider provider = new EnvironmentStorageCredentialProvider(
            Map.of(
                "STOREPORT_LOCALFS_DEV_ACCESS_KEY", "ak",
                "STOREPORT_LOCALFS_DEV_SECRET_KEY", "sk"
            )
        );

        StorageCredentials credentials = provider.resolve(new CredentialRef(CREDENTIAL_TYPE, CREDENTIAL_VALUE, Map.of()));

        assertEquals("ak", credentials.attributes().get("accessKey"));
        assertEquals("sk", credentials.attributes().get("secretKey"));
    }

    /**
     * 验证可通过前缀参数限制变量命名空间。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldResolveCredentialUsingCustomPrefix() {
        EnvironmentStorageCredentialProvider provider = new EnvironmentStorageCredentialProvider(
            Map.of(
                "CUSTOM_LOCALFS_DEV_ACCESS_KEY", "ak",
                "CUSTOM_LOCALFS_DEV_SECRET_KEY", "sk"
            ),
            "custom"
        );

        StorageCredentials credentials = provider.resolve(new CredentialRef(CREDENTIAL_TYPE, CREDENTIAL_VALUE, Map.of()));

        assertEquals("ak", credentials.attributes().get("accessKey"));
        assertEquals("sk", credentials.attributes().get("secretKey"));
    }

    /**
     * 验证缺失环境变量时会抛出领域异常。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectMissingCredentialVariables() {
        EnvironmentStorageCredentialProvider provider = new EnvironmentStorageCredentialProvider(Map.of());

        StorageCredentialException error = assertThrows(StorageCredentialException.class, () ->
            provider.resolve(new CredentialRef(CREDENTIAL_TYPE, CREDENTIAL_VALUE, Map.of()))
        );

        assertEquals("credential not found: env/localfs-dev", error.getMessage());
    }

    /**
     * 验证空白环境变量值会被忽略。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldIgnoreBlankEnvironmentVariableValues() {
        EnvironmentStorageCredentialProvider provider = new EnvironmentStorageCredentialProvider(
            Map.of(
                "STOREPORT_LOCALFS_DEV_ACCESS_KEY", " ",
                "STOREPORT_LOCALFS_DEV_SECRET_KEY", "sk"
            )
        );

        StorageCredentialException error = assertThrows(StorageCredentialException.class, () ->
            provider.resolve(new CredentialRef(CREDENTIAL_TYPE, CREDENTIAL_VALUE, Map.of()))
        );

        assertEquals("credential not found: env/localfs-dev", error.getMessage());
    }

    /**
     * 验证构造器会拒绝空环境映射。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNullEnvironment() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            new EnvironmentStorageCredentialProvider(null)
        );

        assertEquals("environment must not be null", error.getMessage());
    }

    /**
     * 验证构造器会拒绝空白前缀。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectBlankPrefix() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            new EnvironmentStorageCredentialProvider(Map.of(), " ")
        );

        assertEquals("prefix must not be blank", error.getMessage());
    }

    /**
     * 验证可规范化下划线与中划线混合的 value。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldNormalizeCredentialValueForEnvironmentLookup() {
        Map<String, String> environment = new LinkedHashMap<>();
        environment.put("STOREPORT_MINIO_DEV_MAIN_ACCESS_KEY", "ak");
        environment.put("STOREPORT_MINIO_DEV_MAIN_SECRET_KEY", "sk");
        EnvironmentStorageCredentialProvider provider = new EnvironmentStorageCredentialProvider(environment);

        StorageCredentials credentials = provider.resolve(new CredentialRef("env", "minio-dev_main", Map.of()));

        assertEquals("ak", credentials.attributes().get("accessKey"));
        assertEquals("sk", credentials.attributes().get("secretKey"));
    }
}
