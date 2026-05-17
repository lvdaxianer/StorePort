package cc.lvdaxianerplus.storeport.core.model;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.immutableStringMap;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.normalizeOptionalText;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonBlank;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonNegative;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonNull;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

/**
 * 存储对象读取结果，包含对象流与附加元数据。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public final class StoredObject implements AutoCloseable {

    private final String objectKey;
    private final InputStream content;
    private final long contentLength;
    private final String contentType;
    private final Map<String, String> metadata;

    /**
     * 创建存储对象结果。
     *
     * @param objectKey 对象键，不能为空白
     * @param content 对象内容流，不能为空
     * @param contentLength 内容长度
     * @param contentType 内容类型，可为空
     * @param metadata 元数据，可为空
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public StoredObject(
        String objectKey,
        InputStream content,
        long contentLength,
        String contentType,
        Map<String, String> metadata
    ) {
        // 统一模型层基础校验，避免读取结果与请求对象语义不一致。
        this.objectKey = requireNonBlank(objectKey, "objectKey");
        this.content = requireNonNull(content, "content");
        this.contentLength = requireNonNegative(contentLength, "contentLength");
        this.contentType = normalizeOptionalText(contentType);
        this.metadata = immutableStringMap(metadata);
    }

    /**
     * 获取对象键。
     *
     * @return 对象键
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public String objectKey() {
        return objectKey;
    }

    /**
     * 获取对象内容流。
     *
     * @return 对象内容流
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public InputStream content() {
        return content;
    }

    /**
     * 获取内容长度。
     *
     * @return 内容长度
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public long contentLength() {
        return contentLength;
    }

    /**
     * 获取内容类型。
     *
     * @return 内容类型，可为空
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public String contentType() {
        return contentType;
    }

    /**
     * 获取元数据。
     *
     * @return 不可变元数据集合
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public Map<String, String> metadata() {
        return metadata;
    }

    /**
     * 关闭底层内容流。
     *
     * @throws IOException 关闭流失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Override
    public void close() throws IOException {
        // 关闭底层流，避免读取结果持有资源泄漏
        content.close();
    }
}
