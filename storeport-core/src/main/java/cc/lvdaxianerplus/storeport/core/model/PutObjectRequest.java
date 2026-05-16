package cc.lvdaxianerplus.storeport.core.model;

import java.io.InputStream;
import java.util.Map;

/**
 * 对象写入请求。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public record PutObjectRequest(
    String objectKey,
    InputStream content,
    long contentLength,
    String contentType,
    Map<String, String> metadata,
    boolean overwrite
) {

    /**
     * 创建写入请求并完成基本校验。
     *
     * @param objectKey 对象键，不能为空白
     * @param content 内容流，不能为空
     * @param contentLength 内容长度，不能小于 0
     * @param contentType 内容类型，可为空
     * @param metadata 元数据，可为空
     * @param overwrite 是否允许覆盖
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public PutObjectRequest {
        // 校验对象键，避免出现不可定位的对象请求
        if (objectKey == null || objectKey.isBlank()) {
            throw new IllegalArgumentException("objectKey must not be blank");
        } else {
            // 校验内容流，避免 provider 处理空输入
            if (content == null) {
                throw new IllegalArgumentException("content must not be null");
            } else {
                // 校验长度，避免出现非法负数长度
                if (contentLength < 0L) {
                    throw new IllegalArgumentException("contentLength must be greater than or equal to 0");
                } else {
                    // 复制元数据并规范化可选字段，保持请求不可变
                    metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
                    contentType = normalize(contentType);
                }
            }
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
        // 统一空白文本处理，减少后续分支判断
        if (value == null || value.isBlank()) {
            return null;
        } else {
            return value;
        }
    }
}
