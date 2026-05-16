package cc.lvdaxianerplus.storeport.core;

import java.util.Map;

/**
 * 凭证引用信息，描述凭证来源和标识。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public record CredentialRef(String type, String value, Map<String, String> attributes) {

    /**
     * 创建凭证引用并规范化属性。
     *
     * @param type 凭证类型，不能为空白
     * @param value 凭证标识值，不能为空白
     * @param attributes 扩展属性，可为空
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public CredentialRef {
        // 校验凭证类型，避免出现无法识别的引用描述
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("type must not be blank");
        } else {
            // 校验凭证值，保证引用目标始终明确
            if (value == null || value.isBlank()) {
                throw new IllegalArgumentException("value must not be blank");
            } else {
                // 规范化扩展属性，避免外部继续修改内部状态
                attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
            }
        }
    }
}
