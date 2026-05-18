package cc.lvdaxianerplus.storeport.http.spring;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.immutableStringMap;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.normalizeOptionalText;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonBlank;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonNegative;

import java.time.Instant;
import java.util.Map;

/**
 * 对象元信息 HTTP 响应模型。
 *
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
public record StoreObjectMetadataResponse(
    String objectKey,
    long contentLength,
    String contentType,
    String etag,
    Instant lastModified,
    Map<String, String> metadata
) {

    /**
     * 创建元信息响应并完成基础规范化。
     *
     * @param objectKey 对象键
     * @param contentLength 内容长度
     * @param contentType 内容类型
     * @param etag 对象 etag
     * @param lastModified 最后修改时间
     * @param metadata 自定义元数据
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public StoreObjectMetadataResponse {
        objectKey = requireNonBlank(objectKey, "objectKey");
        contentLength = requireNonNegative(contentLength, "contentLength");
        contentType = normalizeOptionalText(contentType);
        etag = normalizeOptionalText(etag);
        metadata = immutableStringMap(metadata);
    }
}
