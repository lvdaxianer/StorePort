package cc.lvdaxianerplus.storeport.core.model;

/**
 * 对象元数据请求。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public record StatObjectRequest(String objectKey) {

    /**
     * 创建元数据请求并校验对象键。
     *
     * @param objectKey 对象键，不能为空白
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public StatObjectRequest {
        // 校验对象键，避免元数据查询落到非法目标
        if (objectKey == null || objectKey.isBlank()) {
            throw new IllegalArgumentException("objectKey must not be blank");
        }
    }
}
