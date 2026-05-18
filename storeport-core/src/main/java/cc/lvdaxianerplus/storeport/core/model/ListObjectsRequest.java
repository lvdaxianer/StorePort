package cc.lvdaxianerplus.storeport.core.model;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.normalizeOptionalText;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requirePositive;

/**
 * 对象列表查询请求。
 *
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
public record ListObjectsRequest(
    String prefix,
    Integer limit
) {

    /**
     * 创建列表请求并完成规范化。
     *
     * @param prefix 对象键前缀，可为空
     * @param limit 返回条数上限，可为空；非空时必须大于 0
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public ListObjectsRequest {
        prefix = normalizeOptionalText(prefix);

        // 显式限制非法 limit，避免 provider 侧重复处理负数或零值。
        if (limit != null) {
            limit = requirePositive(limit, "limit");
        } else {
            // 缺失 limit 时交由调用方或 provider 使用默认策略。
        }
    }
}
