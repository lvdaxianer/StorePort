package cc.lvdaxianerplus.storeport.core.model;

/**
 * 对象存在性判断请求。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public record ExistsObjectRequest(String objectKey) {

    /**
     * 创建存在性请求并校验对象键。
     *
     * @param objectKey 对象键，不能为空白
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public ExistsObjectRequest {
        // 校验对象键，避免存在性判断无法定位目标
        if (objectKey == null || objectKey.isBlank()) {
            throw new IllegalArgumentException("objectKey must not be blank");
        }
    }
}
