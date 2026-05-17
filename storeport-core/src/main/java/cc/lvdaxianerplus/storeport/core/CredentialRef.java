package cc.lvdaxianerplus.storeport.core;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.immutableStringMap;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonBlank;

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
        // 统一调用共享校验，保证凭证模型与其他核心模型语义一致。
        type = requireNonBlank(type, "type");
        value = requireNonBlank(value, "value");
        attributes = immutableStringMap(attributes);
    }
}
