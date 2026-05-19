package cc.lvdaxianerplus.storeport.http.demo;

import cc.lvdaxianerplus.storeport.core.StorageClient;
import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProfileResolver;
import cc.lvdaxianerplus.storeport.core.StorageProvider;
import cc.lvdaxianerplus.storeport.http.spring.StorePortHttpConfiguration;
import cc.lvdaxianerplus.storeport.http.spring.StorePortHttpExceptionHandler;
import cc.lvdaxianerplus.storeport.provider.localfs.LocalFileSystemStorageProvider;
import cc.lvdaxianerplus.storeport.router.DefaultStorageRouter;
import cc.lvdaxianerplus.storeport.router.RoutingStorageClient;
import cc.lvdaxianerplus.storeport.router.StorageRouter;
import cc.lvdaxianerplus.storeport.support.basic.MapBackedStorageProfileResolver;
import java.util.Map;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/**
 * StorePort demo 应用装配配置。
 *
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
@Configuration
@Import({StorePortHttpConfiguration.class, StorePortHttpExceptionHandler.class})
@EnableConfigurationProperties(StorePortDemoProperties.class)
public class StorePortDemoConfiguration {

    /**
     * 注册 localfs provider。
     *
     * @return localfs provider
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Bean
    public StorageProvider storageProvider() {
        return new LocalFileSystemStorageProvider();
    }

    /**
     * 注册默认存储路由器。
     *
     * @param storageProvider 存储 provider
     * @return 存储路由器
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Bean
    public StorageRouter storageRouter(StorageProvider storageProvider) {
        return new DefaultStorageRouter(Map.of(storageProvider.getProviderType(), storageProvider));
    }

    /**
     * 注册 demo profile 解析器。
     *
     * @param properties demo 配置属性
     * @return profile 解析器
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Bean
    public StorageProfileResolver storageProfileResolver(StorePortDemoProperties properties) {
        StorageProfile profile = StorageProfile.builder()
            .profileId(properties.getProfileId())
            .providerType("localfs")
            .bucket(properties.getBucket())
            .properties(Map.of("rootDir", properties.getRootDir()))
            .build();

        return new MapBackedStorageProfileResolver(Map.of(profile.profileId(), profile));
    }

    /**
     * 注册存储客户端。
     *
     * @param storageRouter 存储路由器
     * @param storageProfileResolver profile 解析器
     * @return 存储客户端
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Bean
    public StorageClient storageClient(StorageRouter storageRouter, StorageProfileResolver storageProfileResolver) {
        return new RoutingStorageClient(storageRouter, storageProfileResolver);
    }

    /**
     * 注册 demo 默认资源预置器。
     *
     * @param storageClient 存储客户端
     * @param properties demo 配置属性
     * @return 启动期资源预置器
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Bean
    public ApplicationRunner storePortDemoBootstrapRunner(
        StorageClient storageClient,
        StorePortDemoProperties properties
    ) {
        return new StorePortDemoObjectBootstrapRunner(storageClient, properties);
    }
}
