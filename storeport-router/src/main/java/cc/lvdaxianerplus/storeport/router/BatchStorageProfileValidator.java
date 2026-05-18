package cc.lvdaxianerplus.storeport.router;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonNull;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 批量 profile 启动期校验辅助组件。
 *
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
public final class BatchStorageProfileValidator {

    private final StorageRouter router;

    /**
     * 创建批量 profile 校验器。
     *
     * @param router 存储路由器，不能为空
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public BatchStorageProfileValidator(StorageRouter router) {
        this.router = requireRouter(router);
    }

    /**
     * 按注册表顺序批量校验全部 profile。
     *
     * @param profiles profile 注册表，不能为空
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public void validateAll(Map<String, StorageProfile> profiles) {
        Map<String, StorageProfile> checkedProfiles = requireProfiles(profiles);

        for (Map.Entry<String, StorageProfile> entry : checkedProfiles.entrySet()) {
            validateSingleProfile(entry.getValue());
        }
    }

    /**
     * 按注册表顺序汇总全部 profile 校验结果。
     *
     * @param profiles profile 注册表，不能为空
     * @return 校验汇总结果
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public BatchValidationReport collectAll(Map<String, StorageProfile> profiles) {
        Map<String, StorageProfile> checkedProfiles = requireProfiles(profiles);
        List<String> validProfileIds = new ArrayList<>(checkedProfiles.size());
        Map<String, BatchValidationError> failures = new LinkedHashMap<>();

        for (Map.Entry<String, StorageProfile> entry : checkedProfiles.entrySet()) {
            collectSingleProfile(entry, validProfileIds, failures);
        }

        return new BatchValidationReport(validProfileIds, failures);
    }

    /**
     * 校验路由器不能为空。
     *
     * @param router 存储路由器
     * @return 原始路由器
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private StorageRouter requireRouter(StorageRouter router) {
        return requireNonNull(router, "router");
    }

    /**
     * 校验 profile 注册表不能为空。
     *
     * @param profiles profile 注册表
     * @return 原始注册表
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private Map<String, StorageProfile> requireProfiles(Map<String, StorageProfile> profiles) {
        return requireNonNull(profiles, "profiles");
    }

    /**
     * 对单个 profile 执行显式校验。
     *
     * @param profile 待校验 profile
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private void validateSingleProfile(StorageProfile profile) {
        router.validate(profile);
    }

    /**
     * 收集单个 profile 的校验结果。
     *
     * @param entry profile 注册表项
     * @param validProfileIds 已通过 profile 标识列表
     * @param failures 失败结果映射
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private void collectSingleProfile(
        Map.Entry<String, StorageProfile> entry,
        List<String> validProfileIds,
        Map<String, BatchValidationError> failures
    ) {
        try {
            validateSingleProfile(entry.getValue());
            validProfileIds.add(entry.getKey());
        } catch (RuntimeException error) {
            failures.put(entry.getKey(), BatchValidationError.from(error));
        }
    }
}
