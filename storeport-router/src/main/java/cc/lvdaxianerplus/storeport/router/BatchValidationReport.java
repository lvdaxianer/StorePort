package cc.lvdaxianerplus.storeport.router;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.immutableMap;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonNull;

import java.util.List;
import java.util.Map;

/**
 * 批量 profile 校验汇总结果。
 *
 * @param validProfileIds 校验通过的 profile 标识列表
 * @param failures 校验失败映射，键为 profileId，值为失败原因
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
public record BatchValidationReport(
    List<String> validProfileIds,
    Map<String, BatchValidationError> failures
) {

    /**
     * 创建批量校验汇总结果。
     *
     * @param validProfileIds 校验通过的 profile 标识列表
     * @param failures 校验失败映射
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public BatchValidationReport {
        validProfileIds = List.copyOf(requireNonNull(validProfileIds, "validProfileIds"));
        failures = immutableMap(requireNonNull(failures, "failures"));
    }

    /**
     * 判断是否存在失败项。
     *
     * @return true 表示存在失败项
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public boolean hasFailures() {
        if (failures.isEmpty()) {
            return false;
        } else {
            return true;
        }
    }

    /**
     * 判断是否全部校验通过。
     *
     * @return true 表示全部通过
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public boolean isAllValid() {
        if (hasFailures()) {
            return false;
        } else {
            return true;
        }
    }

    /**
     * 返回总校验数量。
     *
     * @return 总校验数量
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public int totalCount() {
        return validProfileIds.size() + failures.size();
    }

    /**
     * 返回通过数量。
     *
     * @return 通过数量
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public int successCount() {
        return validProfileIds.size();
    }

    /**
     * 返回失败数量。
     *
     * @return 失败数量
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public int failureCount() {
        return failures.size();
    }

    /**
     * 返回失败的 profile 标识列表。
     *
     * @return 失败 profile 标识列表
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public List<String> invalidProfileIds() {
        return List.copyOf(failures.keySet());
    }
}
