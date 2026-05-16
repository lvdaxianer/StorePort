package cc.lvdaxianerplus.storeport.core.model;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import org.junit.jupiter.api.Test;

class StoredObjectTest {

    @Test
    void shouldCloseUnderlyingStream() throws IOException {
        TrackingInputStream inputStream = new TrackingInputStream(new byte[] {1, 2, 3});
        StoredObject object = new StoredObject("images/a.png", inputStream, 3L, "image/png", java.util.Map.of());

        object.close();

        assertTrue(inputStream.closed);
    }

    private static final class TrackingInputStream extends ByteArrayInputStream {
        private boolean closed;

        private TrackingInputStream(byte[] buf) {
            super(buf);
        }

        @Override
        public void close() throws IOException {
            closed = true;
            super.close();
        }
    }
}
