package cc.lvdaxianerplus.storeport.http.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * StorePort HTTP demo 应用入口。
 *
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
@SpringBootApplication(scanBasePackages = "cc.lvdaxianerplus.storeport")
public class StorePortHttpDemoApplication {

    /**
     * 启动 demo 应用。
     *
     * @param args 启动参数
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public static void main(String[] args) {
        SpringApplication.run(StorePortHttpDemoApplication.class, args);
    }
}
