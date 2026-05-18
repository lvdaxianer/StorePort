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
    private static final String TEXT_PLAIN_CONTENT_TYPE = "text/plain";
    private static final String SECONDARY_BOOTSTRAP_OBJECT_KEY = "docs/readme.txt";
    private static final String SECONDARY_BOOTSTRAP_CONTENT = "hello-storeport-doc";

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
        writeObjectWhenMissing(properties.getBootstrapObjectKey(), properties.getBootstrapContent(), properties.getBootstrapContentType());
        writeObjectWhenMissing(SECONDARY_BOOTSTRAP_OBJECT_KEY, SECONDARY_BOOTSTRAP_CONTENT, TEXT_PLAIN_CONTENT_TYPE);
    }

    /**
     * 缺失时写入单个预置对象。
     *
     * @param objectKey 对象键
     * @param content 文本内容
     * @param contentType 内容类型
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private void writeObjectWhenMissing(String objectKey, String content, String contentType) {
        // 已存在对象直接跳过，避免重复启动时因局部对象已存在而冲突。
        if (isObjectPresent(objectKey)) {
            logObjectSkip(objectKey);
        } else {
            writeBootstrapObject(objectKey, content, contentType);
            logObjectWritten(objectKey);
        }
    }

    /**
     * 判断指定对象是否存在。
     *
     * @param objectKey 对象键
     * @return true 表示存在，false 表示不存在
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private boolean isObjectPresent(String objectKey) {
        return storageClient.exists(properties.getProfileId(), new ExistsObjectRequest(objectKey));
    }

    /**
     * 记录单对象跳过日志。
     *
     * @param objectKey 对象键
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private void logObjectSkip(String objectKey) {
        LOGGER.info("[Demo资源预置] 默认资源已存在, profileId={}, objectKey={}", properties.getProfileId(), objectKey);
    }

    /**
     * 记录单对象写入日志。
     *
     * @param objectKey 对象键
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private void logObjectWritten(String objectKey) {
        LOGGER.info("[Demo资源预置] 已写入默认资源, profileId={}, objectKey={}", properties.getProfileId(), objectKey);
    }

    /**
     * 写入单个预置对象。
     *
     * @param objectKey 对象键
     * @param content 文本内容
     * @param contentType 内容类型
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private void writeBootstrapObject(String objectKey, String content, String contentType) {
        byte[] contentBytes = toContentBytes(content);
        storageClient.put(properties.getProfileId(), createBootstrapRequest(objectKey, contentBytes, contentType));
    }

    /**
     * 构建默认对象写入请求。
     *
     * @param objectKey 对象键
     * @param contentBytes 资源内容字节
     * @param contentType 内容类型
     * @return 写入请求
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private PutObjectRequest createBootstrapRequest(String objectKey, byte[] contentBytes, String contentType) {
        return new PutObjectRequest(
            objectKey,
            new ByteArrayInputStream(contentBytes),
            contentBytes.length,
            contentType,
            Map.of(BOOTSTRAP_METADATA_KEY, BOOTSTRAP_METADATA_SOURCE),
            false
        );
    }

    /**
     * 将预置文本转换为 UTF-8 字节。
     *
     * @param content 预置文本
     * @return 预置内容字节
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private byte[] toContentBytes(String content) {
        return content.getBytes(StandardCharsets.UTF_8);
    }
}
