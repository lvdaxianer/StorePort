package cc.lvdaxianerplus.storeport.http.spring;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonNull;

import cc.lvdaxianerplus.storeport.core.StorageClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * StorePort HTTP 只读适配层配置。
 *
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
@Configuration
public class StorePortHttpConfiguration {

    /**
     * 注册资源只读控制器。
     *
     * @param storageClient 存储客户端，不能为空
     * @return 控制器实例
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Bean
    public StoreObjectController storeObjectController(StorageClient storageClient) {
        return new StoreObjectController(requireStorageClient(storageClient));
    }

    /**
     * 校验存储客户端不能为空。
     *
     * @param storageClient 存储客户端
     * @return 原始存储客户端
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private StorageClient requireStorageClient(StorageClient storageClient) {
        return requireNonNull(storageClient, "storageClient");
    }
}
