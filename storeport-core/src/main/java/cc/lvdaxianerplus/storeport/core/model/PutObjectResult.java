package cc.lvdaxianerplus.storeport.core.model;

/**
 * 对象写入结果。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public record PutObjectResult(String objectKey, String etag, long contentLength, String contentType) {

    /**
     * 创建写入结果并校验必填字段。
     *
     * @param objectKey 对象键，不能为空白
     * @param etag etag，可为空
     * @param contentLength 内容长度
     * @param contentType 内容类型，可为空
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public PutObjectResult {
        // 校验对象键，避免返回无法识别的写入结果
        if (objectKey == null || objectKey.isBlank()) {
            throw new IllegalArgumentException("objectKey must not be blank");
        } else {
            // 规范化可选文本字段，保持结果语义稳定
            etag = normalize(etag);
            contentType = normalize(contentType);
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
        // 对空白值做归一化，减少后续判空分支
        if (value == null || value.isBlank()) {
            return null;
        } else {
            return value;
        }
    }
}
