package cc.lvdaxianerplus.storeport.router;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProvider;

/**
 * 存储路由器，根据 profile 选择目标 provider。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public interface StorageRouter {

    /**
     * 根据 profile 路由 provider。
     *
     * @param profile 存储 profile，不能为空
     * @return 对应 provider
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    StorageProvider route(StorageProfile profile);
}
