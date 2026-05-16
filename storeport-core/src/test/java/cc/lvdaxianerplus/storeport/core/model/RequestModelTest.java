package cc.lvdaxianerplus.storeport.core.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RequestModelTest {

    @Test
    void shouldRejectNegativeContentLength() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            new PutObjectRequest("images/a.png", new ByteArrayInputStream(new byte[] {1}), -1L, "image/png", Map.of(), false)
        );

        assertEquals("contentLength must be greater than or equal to 0", error.getMessage());
    }

    @Test
    void shouldCopyMetadataToImmutableMap() {
        PutObjectRequest request = new PutObjectRequest(
            "images/a.png",
            new ByteArrayInputStream(new byte[] {1}),
            1L,
            "image/png",
            Map.of("k", "v"),
            false
        );

        assertEquals("v", request.metadata().get("k"));
        assertThrows(UnsupportedOperationException.class, () -> request.metadata().put("x", "y"));
    }
}
