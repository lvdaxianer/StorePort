package cc.lvdaxianerplus.storeport.http.demo;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import cc.lvdaxianerplus.storeport.core.StorageClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * StorePort HTTP demo 应用上下文测试。
 *
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
@SpringBootTest(
    classes = StorePortHttpDemoApplication.class,
    properties = {
        "storeport.demo.profile-id=local-demo",
        "storeport.demo.root-dir=target/demo-storage",
        "storeport.demo.bucket=assets"
    }
)
class StorePortHttpDemoApplicationTest {

    @Autowired
    private StorageClient storageClient;

    /**
     * 验证 Spring Boot demo 可完成最小上下文装配。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldLoadDemoApplicationContext() {
        assertNotNull(storageClient);
    }
}
