package cc.lvdaxianerplus.storeport.core.model;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.immutableStringMap;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.normalizeOptionalText;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonBlank;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonNegative;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonNull;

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
        // 统一共享校验逻辑，避免请求模型重复维护相同规则。
        objectKey = requireNonBlank(objectKey, "objectKey");
        content = requireNonNull(content, "content");
        contentLength = requireNonNegative(contentLength, "contentLength");
        metadata = immutableStringMap(metadata);
        contentType = normalizeOptionalText(contentType);
    }
}
