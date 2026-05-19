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
    Integer limit,
    String delimiter,
    String cursor,
    boolean recursive
) {

    /**
     * 创建列表请求并完成规范化。
     *
     * @param prefix 对象键前缀，可为空
     * @param limit 返回条数上限，可为空；非空时必须大于 0
     * @param delimiter 目录分隔符，可为空；当前仅支持 /
     * @param cursor 分页游标，可为空
     * @param recursive 是否递归展开目录视图
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public ListObjectsRequest {
        prefix = normalizeOptionalText(prefix);
        delimiter = normalizeOptionalText(delimiter);
        cursor = normalizeOptionalText(cursor);

        // 显式限制非法 limit，避免 provider 侧重复处理负数或零值。
        if (limit != null) {
            limit = requirePositive(limit, "limit");
        } else {
            // 缺失 limit 时交由调用方或 provider 使用默认策略。
        }

        // 当前仅支持标准路径分隔符 /，避免不同 provider 出现不一致目录语义。
        if (delimiter != null && !"/".equals(delimiter)) {
            throw new IllegalArgumentException("delimiter must be / when provided");
        } else {
            // 未提供 delimiter 或使用 / 时允许继续。
        }

        // 递归目录视图必须建立在 delimiter=/ 的目录语义之上。
        if (recursive && delimiter == null) {
            throw new IllegalArgumentException("recursive requires delimiter to be /");
        } else {
            // 非递归或已显式启用目录语义时允许继续。
        }
    }
}
