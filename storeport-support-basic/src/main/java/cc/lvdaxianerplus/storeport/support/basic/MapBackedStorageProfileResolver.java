package cc.lvdaxianerplus.storeport.support.basic;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.immutableMap;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonBlank;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonNull;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProfileResolver;
import cc.lvdaxianerplus.storeport.core.exception.StorageProfileNotFoundException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 基于内存映射的 profile 解析器。
 *
 * @author lvdaxianerplus
 * @date 2026-05-17
 */
public final class MapBackedStorageProfileResolver implements StorageProfileResolver {

    private final Map<String, StorageProfile> profiles;

    /**
     * 创建基于映射的 profile 解析器。
     *
     * @param profiles profile 注册表
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    public MapBackedStorageProfileResolver(Map<String, StorageProfile> profiles) {
        this.profiles = immutableMap(validateProfiles(requireNonNull(profiles, "profiles")));
    }

    /**
     * 按 profileId 解析 profile。
     *
     * @param profileId profile 标识
     * @return 已注册的 profile
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Override
    public StorageProfile resolve(String profileId) {
        String checkedProfileId = requireNonBlank(profileId, "profileId");
        StorageProfile profile = profiles.get(checkedProfileId);

        // 未注册 profile 时统一抛出领域异常，避免调用方感知底层 Map 细节。
        if (profile == null) {
            throw new StorageProfileNotFoundException("profile not found: " + checkedProfileId);
        } else {
            return profile;
        }
    }

    /**
     * 校验并复制 profile 注册表。
     *
     * @param source 原始注册表
     * @return 校验后的注册表副本
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private Map<String, StorageProfile> validateProfiles(Map<String, StorageProfile> source) {
        Map<String, StorageProfile> validatedProfiles = new LinkedHashMap<>(source.size());

        for (Map.Entry<String, StorageProfile> entry : source.entrySet()) {
            String profileId = requireNonBlank(entry.getKey(), "profileId");
            StorageProfile profile = requireNonNull(entry.getValue(), "profile");

            // 注册表键与 profile 自身标识必须一致，避免同一 profile 被错误绑定。
            if (profile.profileId() == null || !profileId.equals(profile.profileId())) {
                throw new IllegalArgumentException("profile.profileId must equal registry key");
            } else {
                validatedProfiles.put(profileId, profile);
            }
        }

        return validatedProfiles;
    }
}
