package cc.lvdaxianerplus.storeport.support.basic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.exception.StorageProfileNotFoundException;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * MapBackedStorageProfileResolver 测试。
 *
 * @author lvdaxianerplus
 * @date 2026-05-17
 */
class MapBackedStorageProfileResolverTest {

    private static final String PROFILE_ID = "local-dev";

    /**
     * 验证可按 profileId 解析已注册 profile。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldResolveRegisteredProfile() {
        StorageProfile profile = createProfile(PROFILE_ID);
        MapBackedStorageProfileResolver resolver = new MapBackedStorageProfileResolver(Map.of(PROFILE_ID, profile));

        StorageProfile resolved = resolver.resolve(PROFILE_ID);

        assertSame(profile, resolved);
    }

    /**
     * 验证缺失 profileId 会抛出领域异常。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectUnknownProfileId() {
        MapBackedStorageProfileResolver resolver = new MapBackedStorageProfileResolver(Map.of(PROFILE_ID, createProfile(PROFILE_ID)));

        StorageProfileNotFoundException error = assertThrows(StorageProfileNotFoundException.class, () ->
            resolver.resolve("missing")
        );

        assertEquals("profile not found: missing", error.getMessage());
    }

    /**
     * 验证空白 profileId 会优先触发参数校验。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectBlankProfileId() {
        MapBackedStorageProfileResolver resolver = new MapBackedStorageProfileResolver(Map.of(PROFILE_ID, createProfile(PROFILE_ID)));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            resolver.resolve(" ")
        );

        assertEquals("profileId must not be blank", error.getMessage());
    }

    /**
     * 验证构造器会拒绝空注册表。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNullProfilesRegistry() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            new MapBackedStorageProfileResolver(null)
        );

        assertEquals("profiles must not be null", error.getMessage());
    }

    /**
     * 验证构造器会拒绝空 profile 实例。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNullProfileEntry() {
        Map<String, StorageProfile> profiles = new HashMap<>();
        profiles.put(PROFILE_ID, null);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            new MapBackedStorageProfileResolver(profiles)
        );

        assertEquals("profile must not be null", error.getMessage());
    }

    /**
     * 验证构造器会拒绝与映射键不一致的 profileId。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectMismatchedProfileIdBinding() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            new MapBackedStorageProfileResolver(Map.of(PROFILE_ID, createProfile("other-id")))
        );

        assertEquals("profile.profileId must equal registry key", error.getMessage());
    }

    /**
     * 构造测试 profile。
     *
     * @param profileId profile 标识
     * @return 测试 profile
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StorageProfile createProfile(String profileId) {
        return StorageProfile.builder()
            .profileId(profileId)
            .providerType("localfs")
            .bucket("assets")
            .build();
    }
}
