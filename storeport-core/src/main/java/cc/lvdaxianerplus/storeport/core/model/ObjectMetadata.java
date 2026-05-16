package cc.lvdaxianerplus.storeport.core.model;

import java.time.Instant;
import java.util.Map;

/**
 * 对象元数据结果。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public record ObjectMetadata(
    String objectKey,
    long contentLength,
    String contentType,
    String etag,
    Instant lastModified,
    Map<String, String> metadata
) {

    /**
     * 创建元数据对象并完成规范化。
     *
     * @param objectKey 对象键，不能为空白
     * @param contentLength 内容长度
     * @param contentType 内容类型，可为空
     * @param etag etag，可为空
     * @param lastModified 最后修改时间，可为空
     * @param metadata 元数据，可为空
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public ObjectMetadata {
        // 校验对象键，避免元数据失去对应对象
        if (objectKey == null || objectKey.isBlank()) {
            throw new IllegalArgumentException("objectKey must not be blank");
        } else {
            // 复制元数据并规范化可选文本字段，保持对象不可变
            metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
            contentType = normalize(contentType);
            etag = normalize(etag);
        }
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
        // 统一空白值处理，便于后续 provider 返回一致语义
        if (value == null || value.isBlank()) {
            return null;
        } else {
            return value;
        }
    }
}
