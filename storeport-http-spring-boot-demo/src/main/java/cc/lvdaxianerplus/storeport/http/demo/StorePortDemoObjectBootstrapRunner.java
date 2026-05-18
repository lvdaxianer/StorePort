package cc.lvdaxianerplus.storeport.http.demo;

import cc.lvdaxianerplus.storeport.core.StorageClient;
import cc.lvdaxianerplus.storeport.core.model.ExistsObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.PutObjectRequest;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;

/**
 * 启动期预置 demo 默认资源，确保 HTTP 示例可直接读取对象。
 *
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
public class StorePortDemoObjectBootstrapRunner implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(StorePortDemoObjectBootstrapRunner.class);
    private static final String BOOTSTRAP_METADATA_SOURCE = "demo-bootstrap";
    private static final String BOOTSTRAP_METADATA_KEY = "source";

    private final StorageClient storageClient;
    private final StorePortDemoProperties properties;

    /**
     * 创建 demo 资源预置运行器。
     *
     * @param storageClient 存储客户端
     * @param properties demo 配置属性
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public StorePortDemoObjectBootstrapRunner(StorageClient storageClient, StorePortDemoProperties properties) {
        this.storageClient = storageClient;
        this.properties = properties;
    }

    /**
     * 在应用启动后预置默认对象。
     *
     * @param args 启动参数
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Override
    public void run(ApplicationArguments args) {
        // 根据显式开关决定是否执行预置，便于保留最小 demo 与可关闭行为。
        if (properties.isBootstrapEnabled()) {
            bootstrapWhenMissing();
        } else {
            LOGGER.info("[Demo资源预置] 已禁用默认资源预置, profileId={}", properties.getProfileId());
        }
    }

    /**
     * 当目标对象不存在时写入默认资源。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private void bootstrapWhenMissing() {
        // 已存在对象直接跳过，避免每次启动重复覆盖用户已写入的 demo 文件。
        if (isBootstrapObjectPresent()) {
            logBootstrapSkip();
        } else {
            writeBootstrapObject();
        }
    }

    /**
     * 判断预置对象是否已经存在。
     *
     * @return true 表示已存在，false 表示不存在
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private boolean isBootstrapObjectPresent() {
        return storageClient.exists(properties.getProfileId(), new ExistsObjectRequest(properties.getBootstrapObjectKey()));
    }

    /**
     * 记录已跳过预置的启动日志。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private void logBootstrapSkip() {
        LOGGER.info(
            "[Demo资源预置] 默认资源已存在, profileId={}, objectKey={}",
            properties.getProfileId(),
            properties.getBootstrapObjectKey()
        );
    }

    /**
     * 写入默认预置对象。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private void writeBootstrapObject() {
        byte[] contentBytes = toBootstrapContentBytes();
        storageClient.put(properties.getProfileId(), createBootstrapRequest(contentBytes));
        LOGGER.info(
            "[Demo资源预置] 已写入默认资源, profileId={}, objectKey={}",
            properties.getProfileId(),
            properties.getBootstrapObjectKey()
        );
    }

    /**
     * 构建默认对象写入请求。
     *
     * @param contentBytes 资源内容字节
     * @return 写入请求
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private PutObjectRequest createBootstrapRequest(byte[] contentBytes) {
        return new PutObjectRequest(
            properties.getBootstrapObjectKey(),
            new ByteArrayInputStream(contentBytes),
            contentBytes.length,
            properties.getBootstrapContentType(),
            Map.of(BOOTSTRAP_METADATA_KEY, BOOTSTRAP_METADATA_SOURCE),
            false
        );
    }

    /**
     * 将预置文本转换为 UTF-8 字节。
     *
     * @return 预置内容字节
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private byte[] toBootstrapContentBytes() {
        return properties.getBootstrapContent().getBytes(StandardCharsets.UTF_8);
    }
}
