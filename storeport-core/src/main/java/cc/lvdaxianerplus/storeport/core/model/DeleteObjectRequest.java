package cc.lvdaxianerplus.storeport.core.model;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonBlank;

/**
 * 对象删除请求。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public record DeleteObjectRequest(String objectKey) {

    /**
     * 创建删除请求并校验对象键。
     *
     * @param objectKey 对象键，不能为空白
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public DeleteObjectRequest {
        // 校验对象键，避免删除请求指向不明确目标
        objectKey = requireNonBlank(objectKey, "objectKey");
    }
}
