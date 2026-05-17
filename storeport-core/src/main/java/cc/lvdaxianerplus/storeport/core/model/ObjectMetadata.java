package cc.lvdaxianerplus.storeport.core.model;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.immutableStringMap;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.normalizeOptionalText;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonBlank;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonNegative;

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
        // 元数据结果必须维持合法对象键与非负长度约束。
        objectKey = requireNonBlank(objectKey, "objectKey");
        contentLength = requireNonNegative(contentLength, "contentLength");
        metadata = immutableStringMap(metadata);
        contentType = normalizeOptionalText(contentType);
        etag = normalizeOptionalText(etag);
    }
}
