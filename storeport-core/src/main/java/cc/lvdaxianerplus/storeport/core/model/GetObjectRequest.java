package cc.lvdaxianerplus.storeport.core.model;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonBlank;

/**
 * 对象读取请求。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public record GetObjectRequest(String objectKey) {

    /**
     * 创建读取请求并校验对象键。
     *
     * @param objectKey 对象键，不能为空白
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public GetObjectRequest {
        // 校验对象键，避免生成不可用读取请求
        objectKey = requireNonBlank(objectKey, "objectKey");
    }
}
