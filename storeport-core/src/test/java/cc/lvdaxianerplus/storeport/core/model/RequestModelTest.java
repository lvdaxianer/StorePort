package cc.lvdaxianerplus.storeport.core.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * 请求模型测试。
 *
 * @author lvdaxianerplus
 * @date 2026-05-17
 */
class RequestModelTest {

    private static final String OBJECT_KEY = "images/a.png";
    private static final String CONTENT_TYPE_PNG = "image/png";

    /**
     * 验证负数内容长度会被拒绝。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNegativeContentLength() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            new PutObjectRequest(OBJECT_KEY, new ByteArrayInputStream(new byte[] {1}), -1L, CONTENT_TYPE_PNG, Map.of(), false)
        );

        assertEquals("contentLength must be greater than or equal to 0", error.getMessage());
    }

    /**
     * 验证元数据会被复制为不可变集合。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldCopyMetadataToImmutableMap() {
        PutObjectRequest request = new PutObjectRequest(
            OBJECT_KEY,
            new ByteArrayInputStream(new byte[] {1}),
            1L,
            CONTENT_TYPE_PNG,
            Map.of("k", "v"),
            false
        );

        assertEquals("v", request.metadata().get("k"));
        assertThrows(UnsupportedOperationException.class, () -> request.metadata().put("x", "y"));
    }
}
