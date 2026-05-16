package cc.lvdaxianerplus.storeport.testing;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProvider;

/**
 * provider 契约测试上下文，向共享测试提供被测对象和配置。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public interface StorageProviderContractContext {

    /**
     * 获取被测 provider。
     *
     * @return 被测 provider
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    StorageProvider provider();

    /**
     * 获取有效 profile。
     *
     * @return 有效 profile
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    StorageProfile validProfile();

    /**
     * 获取非法 profile。
     *
     * @return 非法 profile
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    StorageProfile invalidProfile();

    /**
     * 获取测试对象 key 前缀。
     *
     * @return 唯一 key 前缀
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    String keyPrefix();
}
