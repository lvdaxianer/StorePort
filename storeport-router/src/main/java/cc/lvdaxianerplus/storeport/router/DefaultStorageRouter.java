package cc.lvdaxianerplus.storeport.router;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.immutableMap;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonNull;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProvider;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidConfigException;
import java.util.Map;

/**
 * 默认存储路由器，通过 providerType 查找已注册 provider。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public final class DefaultStorageRouter implements StorageRouter {

    private static final String MISSING_PROVIDER_MESSAGE = "no provider registered for type: ";

    private final Map<String, StorageProvider> providers;

    /**
     * 创建默认路由器。
     *
     * @param providers 已注册 provider 集合
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public DefaultStorageRouter(Map<String, StorageProvider> providers) {
        this.providers = immutableMap(requireNonNull(providers, "providers"));
    }

    /**
     * 根据 profile 路由 provider。
     *
     * @param profile 存储 profile，不能为空
     * @return 匹配到的 provider
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Override
    public StorageProvider route(StorageProfile profile) {
        StorageProfile checkedProfile = requireNonNull(profile, "profile");
        StorageProvider provider = providers.get(checkedProfile.providerType());

        // 当 providerType 未注册时直接失败，避免调用链继续下沉
        if (provider == null) {
            throw new StorageInvalidConfigException(MISSING_PROVIDER_MESSAGE + checkedProfile.providerType());
        } else {
            return provider;
        }
    }

    /**
     * 触发目标 provider 的 profile 显式校验。
     *
     * @param profile 存储 profile，不能为空
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Override
    public void validate(StorageProfile profile) {
        StorageProfile checkedProfile = requireNonNull(profile, "profile");
        route(checkedProfile).validateProfile(checkedProfile);
    }
}
