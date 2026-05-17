package cc.lvdaxianerplus.storeport.core.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * StoredObject 测试。
 *
 * @author lvdaxianerplus
 * @date 2026-05-17
 */
class StoredObjectTest {

    private static final String OBJECT_KEY = "images/a.png";
    private static final String CONTENT_TYPE_PNG = "image/png";

    /**
     * 验证关闭结果对象时会关闭底层流。
     *
     * @throws IOException 关闭失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldCloseUnderlyingStream() throws IOException {
        TrackingInputStream inputStream = new TrackingInputStream(new byte[] {1, 2, 3});
        StoredObject object = new StoredObject(OBJECT_KEY, inputStream, 3L, CONTENT_TYPE_PNG, Map.of());

        object.close();

        assertTrue(inputStream.closed);
    }

    /**
     * 验证负数内容长度会被拒绝。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNegativeContentLength() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            new StoredObject(OBJECT_KEY, new ByteArrayInputStream(new byte[] {1}), -1L, CONTENT_TYPE_PNG, Map.of())
        );

        assertEquals("contentLength must be greater than or equal to 0", error.getMessage());
    }

    /**
     * 验证空白对象键和空内容流会被拒绝。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectBlankObjectKeyAndNullContent() {
        IllegalArgumentException objectKeyError = assertThrows(IllegalArgumentException.class, () ->
            new StoredObject(" ", new ByteArrayInputStream(new byte[] {1}), 1L, CONTENT_TYPE_PNG, Map.of())
        );
        IllegalArgumentException contentError = assertThrows(IllegalArgumentException.class, () ->
            new StoredObject(OBJECT_KEY, null, 1L, CONTENT_TYPE_PNG, Map.of())
        );

        assertEquals("objectKey must not be blank", objectKeyError.getMessage());
        assertEquals("content must not be null", contentError.getMessage());
    }

    /**
     * 验证空白内容类型会被归一化为空值。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldNormalizeBlankContentType() {
        StoredObject object = new StoredObject(OBJECT_KEY, new ByteArrayInputStream(new byte[] {1}), 1L, " ", Map.of());

        assertNull(object.contentType());
    }

    /**
     * 验证元数据会复制为不可变集合。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldCopyMetadataToImmutableMap() {
        Map<String, String> mutableMetadata = new HashMap<>();
        mutableMetadata.put("k", "v");
        StoredObject object = new StoredObject(
            OBJECT_KEY,
            new ByteArrayInputStream(new byte[] {1}),
            1L,
            CONTENT_TYPE_PNG,
            mutableMetadata
        );

        mutableMetadata.put("k", "changed");
        assertEquals("v", object.metadata().get("k"));
        assertThrows(UnsupportedOperationException.class, () -> object.metadata().put("x", "y"));
    }

    /**
     * 可观测关闭行为的跟踪输入流。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private static final class TrackingInputStream extends ByteArrayInputStream {
        private boolean closed;

        /**
         * 创建跟踪输入流。
         *
         * @param buf 初始字节数组
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        private TrackingInputStream(byte[] buf) {
            super(buf);
        }

        /**
         * 关闭输入流并记录关闭状态。
         *
         * @throws IOException 关闭失败时抛出
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public void close() throws IOException {
            closed = true;
            super.close();
        }
    }
}
