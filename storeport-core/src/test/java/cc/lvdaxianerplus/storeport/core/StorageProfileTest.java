package cc.lvdaxianerplus.storeport.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * StorageProfile 测试。
 *
 * @author lvdaxianerplus
 * @date 2026-05-17
 */
class StorageProfileTest {

    private static final String ROOT_DIR_PROPERTY = "rootDir";
    private static final String ROOT_DIR_VALUE = "/tmp/storeport";

    /**
     * 验证空白 providerType 会被拒绝。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectBlankProviderType() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            StorageProfile.builder()
                .profileId("local-dev")
                .providerType(" ")
                .bucket("assets")
                .properties(Map.of(ROOT_DIR_PROPERTY, ROOT_DIR_VALUE))
                .build()
        );

        assertEquals("providerType must not be blank", error.getMessage());
    }

    /**
     * 验证空白 bucket 会被拒绝。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectBlankBucket() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            StorageProfile.builder()
                .profileId("local-dev")
                .providerType("localfs")
                .bucket(" ")
                .properties(Map.of(ROOT_DIR_PROPERTY, ROOT_DIR_VALUE))
                .build()
        );

        assertEquals("bucket must not be blank", error.getMessage());
    }

    /**
     * 验证扩展属性会暴露为不可变集合。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldExposeImmutableProperties() {
        StorageProfile profile = StorageProfile.builder()
            .profileId("local-dev")
            .providerType("localfs")
            .bucket("assets")
            .properties(Map.of(ROOT_DIR_PROPERTY, ROOT_DIR_VALUE))
            .build();

        assertEquals(ROOT_DIR_VALUE, profile.properties().get(ROOT_DIR_PROPERTY));
        assertThrows(UnsupportedOperationException.class, () -> profile.properties().put("x", "y"));
    }

    /**
     * 验证可选文本字段会被归一化为空值。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldNormalizeOptionalTextFields() {
        StorageProfile profile = StorageProfile.builder()
            .profileId(" ")
            .providerType("localfs")
            .endpoint(" ")
            .region(" ")
            .bucket("assets")
            .build();

        assertNull(profile.profileId());
        assertNull(profile.endpoint());
        assertNull(profile.region());
    }

    /**
     * 验证扩展属性会复制外部可变映射。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldCopyMutableProperties() {
        Map<String, String> mutableProperties = new HashMap<>();
        mutableProperties.put(ROOT_DIR_PROPERTY, ROOT_DIR_VALUE);
        StorageProfile profile = StorageProfile.builder()
            .providerType("localfs")
            .bucket("assets")
            .properties(mutableProperties)
            .build();

        mutableProperties.put(ROOT_DIR_PROPERTY, "/tmp/other");
        assertEquals(ROOT_DIR_VALUE, profile.properties().get(ROOT_DIR_PROPERTY));
    }
}
