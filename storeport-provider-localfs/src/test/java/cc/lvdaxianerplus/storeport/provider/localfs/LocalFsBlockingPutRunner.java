package cc.lvdaxianerplus.storeport.provider.localfs;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.model.PutObjectRequest;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * 跨进程并发测试用的阻塞写入辅助入口。
 *
 * @author lvdaxianerplus
 * @date 2026-05-17
 */
public final class LocalFsBlockingPutRunner {

    private static final String ROOT_DIR_PROPERTY = "rootDir";
    private static final String PROVIDER_TYPE = "localfs";
    private static final String CONTENT_TYPE_TEXT = "text/plain";

    /**
     * 禁止实例化工具类。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private LocalFsBlockingPutRunner() {
        throw new IllegalStateException("LocalFsBlockingPutRunner must not be instantiated");
    }

    /**
     * 运行阻塞写入流程。
     *
     * @param args 依次为 rootDir、bucket、objectKey、startedFile、releaseFile
     * @throws Exception 执行失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    public static void main(String[] args) throws Exception {
        Path rootDir = Path.of(args[0]);
        String bucket = args[1];
        String objectKey = args[2];
        Path startedFile = Path.of(args[3]);
        Path releaseFile = Path.of(args[4]);
        LocalFileSystemStorageProvider provider = new LocalFileSystemStorageProvider();
        StorageProfile profile = StorageProfile.builder()
            .profileId("process-runner")
            .providerType(PROVIDER_TYPE)
            .bucket(bucket)
            .properties(Map.of(ROOT_DIR_PROPERTY, rootDir.toString()))
            .build();
        byte[] bytes = "first".getBytes(StandardCharsets.UTF_8);

        provider.put(
            profile,
            new PutObjectRequest(
                objectKey,
                new ProcessBlockingInputStream(bytes, startedFile, releaseFile),
                bytes.length,
                CONTENT_TYPE_TEXT,
                Map.of("author", "first"),
                true
            )
        );
    }

    /**
     * 在首字节后阻塞直到外部释放的输入流。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private static final class ProcessBlockingInputStream extends InputStream {

        private final byte[] data;
        private final Path startedFile;
        private final Path releaseFile;
        private int index;
        private boolean blocked;

        /**
         * 创建阻塞输入流。
         *
         * @param data 预置字节内容
         * @param startedFile 已开始读取标记文件
         * @param releaseFile 继续执行标记文件
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        private ProcessBlockingInputStream(byte[] data, Path startedFile, Path releaseFile) {
            this.data = data;
            this.startedFile = startedFile;
            this.releaseFile = releaseFile;
        }

        /**
         * 读取单个字节，并在首字节后等待释放标记。
         *
         * @return 读取字节；结束时返回 -1
         * @throws IOException 等待被中断时抛出
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        @Override
        public int read() throws IOException {
            if (index >= data.length) {
                return -1;
            } else {
                int value = data[index++] & 0xFF;

                if (!blocked) {
                    blocked = true;
                    Files.writeString(startedFile, "started", StandardCharsets.UTF_8);
                    waitForRelease();
                } else {
                    // 首字节之后继续输出剩余内容。
                }

                return value;
            }
        }

        /**
         * 轮询等待释放文件出现。
         *
         * @throws IOException 等待中断时抛出
         * @author lvdaxianerplus
         * @date 2026-05-17
         */
        private void waitForRelease() throws IOException {
            while (!Files.exists(releaseFile)) {
                try {
                    Thread.sleep(20L);
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                    throw new IOException("blocking process interrupted", error);
                }
            }
        }
    }
}
