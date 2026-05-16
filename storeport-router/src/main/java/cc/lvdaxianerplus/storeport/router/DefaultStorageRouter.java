package cc.lvdaxianerplus.storeport.router;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProvider;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidConfigException;
import java.util.Map;
import java.util.Objects;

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
        this.providers = Map.copyOf(Objects.requireNonNull(providers, "providers must not be null"));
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
        StorageProfile checkedProfile = Objects.requireNonNull(profile, "profile must not be null");
        StorageProvider provider = providers.get(checkedProfile.providerType());

        // 当 providerType 未注册时直接失败，避免调用链继续下沉
        if (provider == null) {
            throw new StorageInvalidConfigException(MISSING_PROVIDER_MESSAGE + checkedProfile.providerType());
        } else {
            return provider;
        }
    }
}
