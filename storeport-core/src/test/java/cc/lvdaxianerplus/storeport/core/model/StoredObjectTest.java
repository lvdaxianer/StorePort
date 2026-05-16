package cc.lvdaxianerplus.storeport.core.model;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import org.junit.jupiter.api.Test;

/**
 * StoredObject 测试。
 *
 * @author lvdaxianerplus
 * @date 2026-05-17
 */
class StoredObjectTest {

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
        StoredObject object = new StoredObject("images/a.png", inputStream, 3L, "image/png", java.util.Map.of());

        object.close();

        assertTrue(inputStream.closed);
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
