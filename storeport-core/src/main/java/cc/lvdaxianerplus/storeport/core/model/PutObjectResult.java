package cc.lvdaxianerplus.storeport.core.model;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.normalizeOptionalText;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonBlank;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonNegative;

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
        // 写入结果必须保持合法长度与稳定的可选字段语义。
        objectKey = requireNonBlank(objectKey, "objectKey");
        contentLength = requireNonNegative(contentLength, "contentLength");
        etag = normalizeOptionalText(etag);
        contentType = normalizeOptionalText(contentType);
    }
}
