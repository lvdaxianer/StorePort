package cc.lvdaxianerplus.storeport.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import org.junit.jupiter.api.Test;

class StorageProfileTest {

    @Test
    void shouldRejectBlankProviderType() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            StorageProfile.builder()
                .profileId("local-dev")
                .providerType(" ")
                .bucket("assets")
                .properties(Map.of("rootDir", "/tmp/storeport"))
                .build()
        );

        assertEquals("providerType must not be blank", error.getMessage());
    }

    @Test
    void shouldExposeImmutableProperties() {
        StorageProfile profile = StorageProfile.builder()
            .profileId("local-dev")
            .providerType("localfs")
            .bucket("assets")
            .properties(Map.of("rootDir", "/tmp/storeport"))
            .build();

        assertEquals("/tmp/storeport", profile.properties().get("rootDir"));
        assertThrows(UnsupportedOperationException.class, () -> profile.properties().put("x", "y"));
    }
}
