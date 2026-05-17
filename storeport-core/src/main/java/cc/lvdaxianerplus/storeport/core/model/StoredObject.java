package cc.lvdaxianerplus.storeport.core.model;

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
        // 校验对象键，避免结果对象失去定位信息
        if (objectKey == null || objectKey.isBlank()) {
            throw new IllegalArgumentException("objectKey must not be blank");
        } else {
            // 校验内容流，避免返回不可读取的对象
            if (content == null) {
                throw new IllegalArgumentException("content must not be null");
            } else {
                // 校验长度，避免返回带有非法负数长度的对象结果
                if (contentLength < 0L) {
                    throw new IllegalArgumentException("contentLength must be greater than or equal to 0");
                } else {
                    this.objectKey = objectKey;
                    this.content = content;
                    this.contentLength = contentLength;
                    this.contentType = normalize(contentType);
                    this.metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
                }
            }
        }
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

    /**
     * 规范化可选文本字段。
     *
     * @param value 输入值
     * @return 空白值返回 null，其余原样返回
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    private static String normalize(String value) {
        // 统一可选文本处理，减少上层判空分支
        if (value == null || value.isBlank()) {
            return null;
        } else {
            return value;
        }
    }
}
