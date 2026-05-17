package cc.lvdaxianerplus.storeport.support.basic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import cc.lvdaxianerplus.storeport.core.CredentialRef;
import cc.lvdaxianerplus.storeport.core.StorageCredentials;
import cc.lvdaxianerplus.storeport.core.exception.StorageCredentialException;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * MapBackedStorageCredentialProvider 测试。
 *
 * @author lvdaxianerplus
 * @date 2026-05-17
 */
class MapBackedStorageCredentialProviderTest {

    private static final String CREDENTIAL_TYPE = "env";
    private static final String CREDENTIAL_VALUE = "localfs-dev";

    /**
     * 验证可按 type 与 value 解析已注册凭证。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldResolveRegisteredCredential() {
        StorageCredentials credentials = new StorageCredentials(Map.of("token", "secret"));
        MapBackedStorageCredentialProvider provider = new MapBackedStorageCredentialProvider(
            Map.of(CREDENTIAL_TYPE, Map.of(CREDENTIAL_VALUE, credentials))
        );

        StorageCredentials resolved = provider.resolve(new CredentialRef(CREDENTIAL_TYPE, CREDENTIAL_VALUE, Map.of()));

        assertSame(credentials, resolved);
    }

    /**
     * 验证缺失凭证会抛出领域异常。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectUnknownCredential() {
        MapBackedStorageCredentialProvider provider = new MapBackedStorageCredentialProvider(
            Map.of(CREDENTIAL_TYPE, Map.of(CREDENTIAL_VALUE, new StorageCredentials(Map.of("token", "secret"))))
        );

        StorageCredentialException error = assertThrows(StorageCredentialException.class, () ->
            provider.resolve(new CredentialRef(CREDENTIAL_TYPE, "missing", Map.of()))
        );

        assertEquals("credential not found: env/missing", error.getMessage());
    }

    /**
     * 验证空 credentialRef 会优先触发参数校验。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNullCredentialRef() {
        MapBackedStorageCredentialProvider provider = new MapBackedStorageCredentialProvider(
            Map.of(CREDENTIAL_TYPE, Map.of(CREDENTIAL_VALUE, new StorageCredentials(Map.of("token", "secret"))))
        );

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            provider.resolve(null)
        );

        assertEquals("credentialRef must not be null", error.getMessage());
    }

    /**
     * 验证构造器会拒绝空凭证注册表。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNullCredentialRegistry() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            new MapBackedStorageCredentialProvider(null)
        );

        assertEquals("credentialsByType must not be null", error.getMessage());
    }

    /**
     * 验证构造器会拒绝空内部映射。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNullCredentialTypeEntries() {
        Map<String, Map<String, StorageCredentials>> credentialsByType = new HashMap<>();
        credentialsByType.put(CREDENTIAL_TYPE, null);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            new MapBackedStorageCredentialProvider(credentialsByType)
        );

        assertEquals("credentials must not be null", error.getMessage());
    }

    /**
     * 验证构造器会拒绝空凭证对象。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNullCredentialEntry() {
        Map<String, StorageCredentials> credentials = new HashMap<>();
        credentials.put(CREDENTIAL_VALUE, null);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            new MapBackedStorageCredentialProvider(Map.of(CREDENTIAL_TYPE, credentials))
        );

        assertEquals("credential must not be null", error.getMessage());
    }
}
