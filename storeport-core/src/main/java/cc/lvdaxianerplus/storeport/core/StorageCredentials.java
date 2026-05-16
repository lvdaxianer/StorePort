package cc.lvdaxianerplus.storeport.core;

import java.util.Map;

/**
 * 存储凭证载体，封装 provider 使用的键值型凭证属性。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public record StorageCredentials(Map<String, String> attributes) {

    /**
     * 创建存储凭证对象并复制属性。
     *
     * @param attributes 凭证属性，可为空
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public StorageCredentials {
        // 规范化属性，确保凭证对象保持不可变
        attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
    }
}
