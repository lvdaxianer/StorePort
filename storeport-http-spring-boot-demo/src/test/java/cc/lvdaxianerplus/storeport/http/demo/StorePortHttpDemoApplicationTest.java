package cc.lvdaxianerplus.storeport.http.demo;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.http.HttpHeaders.IF_NONE_MATCH;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cc.lvdaxianerplus.storeport.core.StorageClient;
import cc.lvdaxianerplus.storeport.core.model.ExistsObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.StatObjectRequest;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/**
 * StorePort HTTP demo 应用上下文测试。
 *
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
@AutoConfigureMockMvc
@SpringBootTest(
    classes = StorePortHttpDemoApplication.class,
    properties = {
        "storeport.demo.profile-id=local-demo",
        "storeport.demo.root-dir=target/demo-storage",
        "storeport.demo.bucket=assets"
    }
)
class StorePortHttpDemoApplicationTest {

    private static final String PROFILE_ID = "local-demo";
    private static final String OBJECT_KEY = "images/logo.txt";
    private static final String SECONDARY_OBJECT_KEY = "docs/readme.txt";
    private static final String CONTENT_TYPE = "text/plain";
    private static final String BOOTSTRAP_SOURCE = "demo-bootstrap";
    private static final String EXPECTED_CONTENT = "hello-storeport-demo";

    @Autowired
    private StorageClient storageClient;

    @Autowired
    private MockMvc mockMvc;

    /**
     * 验证 Spring Boot demo 可完成最小上下文装配。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldLoadDemoApplicationContext() {
        assertNotNull(storageClient);
        assertNotNull(mockMvc);
        assertTrue(storageClient.exists(PROFILE_ID, new ExistsObjectRequest(OBJECT_KEY)));
        assertTrue(storageClient.exists(PROFILE_ID, new ExistsObjectRequest(SECONDARY_OBJECT_KEY)));
    }

    /**
     * 验证 demo GET 接口可直接返回预置对象内容。
     *
     * @throws Exception MVC 调用失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldReadBootstrapObjectThroughHttpGet() throws Exception {
        mockMvc.perform(get("/objects/{profileId}", PROFILE_ID).param("objectKey", OBJECT_KEY))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type", CONTENT_TYPE))
            .andExpect(header().string("X-StorePort-Meta-source", BOOTSTRAP_SOURCE))
            .andExpect(content().bytes(EXPECTED_CONTENT.getBytes(StandardCharsets.UTF_8)));
    }

    /**
     * 验证 demo HEAD 接口可直接返回预置对象头信息。
     *
     * @throws Exception MVC 调用失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldReadBootstrapObjectHeadersThroughHttpHead() throws Exception {
        mockMvc.perform(head("/objects/{profileId}", PROFILE_ID).param("objectKey", OBJECT_KEY))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type", CONTENT_TYPE))
            .andExpect(header().string("X-StorePort-Meta-source", BOOTSTRAP_SOURCE))
            .andExpect(header().longValue("Content-Length", EXPECTED_CONTENT.getBytes(StandardCharsets.UTF_8).length));
    }

    /**
     * 验证 demo GET 接口支持基于 etag 的条件读取。
     *
     * @throws Exception MVC 调用失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldReturnNotModifiedForConditionalDemoGet() throws Exception {
        String etag = storageClient.stat(PROFILE_ID, new StatObjectRequest(OBJECT_KEY)).etag();

        mockMvc.perform(get("/objects/{profileId}", PROFILE_ID).param("objectKey", OBJECT_KEY).header(IF_NONE_MATCH, "\"" + etag + "\""))
            .andExpect(status().isNotModified())
            .andExpect(header().string("ETag", "\"" + etag + "\""));
    }

    /**
     * 验证 demo metadata 接口可直接返回结构化元信息。
     *
     * @throws Exception MVC 调用失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldReadBootstrapMetadataThroughHttp() throws Exception {
        mockMvc.perform(get("/objects/{profileId}/metadata", PROFILE_ID).param("objectKey", OBJECT_KEY))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("\"objectKey\":\"" + OBJECT_KEY + "\"")))
            .andExpect(content().string(containsString("\"contentType\":\"" + CONTENT_TYPE + "\"")))
            .andExpect(content().string(containsString("\"source\":\"" + BOOTSTRAP_SOURCE + "\"")));
    }

    /**
     * 验证 demo 列表接口可返回多个预置对象。
     *
     * @throws Exception MVC 调用失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldListBootstrapObjectsThroughHttp() throws Exception {
        mockMvc.perform(get("/objects/{profileId}/list", PROFILE_ID).param("limit", "10"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("\"objectKey\":\"" + OBJECT_KEY + "\"")))
            .andExpect(content().string(containsString("\"objectKey\":\"" + SECONDARY_OBJECT_KEY + "\"")));
    }

    /**
     * 验证 demo 列表接口支持目录视图浏览。
     *
     * @throws Exception MVC 调用失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldListCommonPrefixesThroughHttp() throws Exception {
        mockMvc.perform(get("/objects/{profileId}/list", PROFILE_ID).param("prefix", "").param("delimiter", "/").param("limit", "10"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("\"commonPrefixes\":[\"docs/\",\"images/\"]")));
    }

    /**
     * 验证 demo 列表接口支持递归目录展开。
     *
     * @throws Exception MVC 调用失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldExpandRecursiveListThroughHttp() throws Exception {
        mockMvc.perform(get("/objects/{profileId}/list", PROFILE_ID).param("prefix", "").param("delimiter", "/").param("recursive", "true").param("limit", "10"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("\"objectKey\":\"" + OBJECT_KEY + "\"")))
            .andExpect(content().string(containsString("\"objectKey\":\"" + SECONDARY_OBJECT_KEY + "\"")))
            .andExpect(content().string(containsString("\"commonPrefixes\":[]")))
            .andExpect(content().string(containsString("\"truncated\":false")));
    }

    /**
     * 验证 demo 列表接口支持分页游标。
     *
     * @throws Exception MVC 调用失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldPaginateListThroughHttp() throws Exception {
        mockMvc.perform(get("/objects/{profileId}/list", PROFILE_ID).param("limit", "1"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("\"truncated\":true")))
            .andExpect(content().string(containsString("\"nextCursor\"")));
    }

    /**
     * 验证 demo 集成场景下非法参数仍会返回统一 400 错误响应。
     *
     * @throws Exception MVC 调用失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldReturnUnifiedBadRequestThroughDemoHttp() throws Exception {
        mockMvc.perform(get("/objects/{profileId}/list", PROFILE_ID).param("delimiter", "-"))
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("\"code\":\"INVALID_REQUEST\"")))
            .andExpect(content().string(containsString("\"message\":\"delimiter must be / when provided\"")))
            .andExpect(content().string(containsString("\"status\":400")))
            .andExpect(content().string(containsString("\"path\":\"/objects/" + PROFILE_ID + "/list\"")))
            .andExpect(content().string(containsString("\"timestamp\"")));
    }

    /**
     * 验证 demo 集成场景下缺失对象会返回统一 404 错误响应。
     *
     * @throws Exception MVC 调用失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    @Test
    void shouldReturnUnifiedNotFoundThroughDemoHttp() throws Exception {
        mockMvc.perform(get("/objects/{profileId}/metadata", PROFILE_ID).param("objectKey", "missing/not-found.txt"))
            .andExpect(status().isNotFound())
            .andExpect(content().string(containsString("\"code\":\"NOT_FOUND\"")))
            .andExpect(content().string(containsString("\"message\":\"object not found: missing/not-found.txt\"")))
            .andExpect(content().string(containsString("\"status\":404")))
            .andExpect(content().string(containsString("\"path\":\"/objects/" + PROFILE_ID + "/metadata\"")))
            .andExpect(content().string(containsString("\"timestamp\"")));
    }
}
