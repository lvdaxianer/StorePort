package cc.lvdaxianerplus.storeport.http.spring;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cc.lvdaxianerplus.storeport.core.StorageClient;
import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.exception.StorageNotFoundException;
import cc.lvdaxianerplus.storeport.core.model.DeleteObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ExistsObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.GetObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ListObjectsRequest;
import cc.lvdaxianerplus.storeport.core.model.ListObjectsResult;
import cc.lvdaxianerplus.storeport.core.model.ObjectMetadata;
import cc.lvdaxianerplus.storeport.core.model.PutObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.PutObjectResult;
import cc.lvdaxianerplus.storeport.core.model.StatObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.StoredObject;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * StoreObjectController 的 Spring MVC 路由测试。
 *
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
class StoreObjectControllerMvcTest {

    private static final String PROFILE_ID = "memory-dev";
    private static final String OBJECT_KEY = "nested/path/logo.txt";
    private static final String ETAG = "\"demo-etag\"";

    /**
     * 验证 GET 路由可匹配多级 objectKey。
     *
     * @throws Exception MVC 调用失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldServeNestedObjectKeyThroughMvcRoute() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new StoreObjectController(new StubStorageClient())).build();

        mockMvc.perform(get("/objects/{profileId}", PROFILE_ID).param("objectKey", OBJECT_KEY))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type", "text/plain"))
            .andExpect(header().string("ETag", ETAG))
            .andExpect(content().bytes("hello-http".getBytes(StandardCharsets.UTF_8)));
    }

    /**
     * 验证 HEAD 路由可返回头信息。
     *
     * @throws Exception MVC 调用失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldServeHeadRequestThroughMvcRoute() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new StoreObjectController(new StubStorageClient())).build();

        mockMvc.perform(head("/objects/{profileId}", PROFILE_ID).param("objectKey", OBJECT_KEY))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type", "text/plain"))
            .andExpect(header().string("ETag", ETAG));
    }

    /**
     * 验证条件 GET 命中后返回 304。
     *
     * @throws Exception MVC 调用失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldReturnNotModifiedThroughMvcRoute() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new StoreObjectController(new StubStorageClient())).build();

        mockMvc.perform(get("/objects/{profileId}", PROFILE_ID).param("objectKey", OBJECT_KEY).header("If-None-Match", ETAG))
            .andExpect(status().isNotModified())
            .andExpect(header().string("ETag", ETAG));
    }

    /**
     * 验证 metadata 路由可返回 JSON 元信息。
     *
     * @throws Exception MVC 调用失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldServeMetadataRouteThroughMvc() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new StoreObjectController(new StubStorageClient())).build();

        mockMvc.perform(get("/objects/{profileId}/metadata", PROFILE_ID).param("objectKey", OBJECT_KEY))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("\"objectKey\":\"" + OBJECT_KEY + "\"")))
            .andExpect(content().string(containsString("\"contentType\":\"text/plain\"")))
            .andExpect(content().string(containsString("\"etag\":\"demo-etag\"")))
            .andExpect(content().string(containsString("\"source\":\"demo\"")));
    }

    /**
     * 验证列表路由可返回 JSON 列表。
     *
     * @throws Exception MVC 调用失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldServeListRouteThroughMvc() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new StoreObjectController(new StubStorageClient())).build();

        mockMvc.perform(get("/objects/{profileId}/list", PROFILE_ID).param("prefix", "images/").param("limit", "1"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("\"objects\"")))
            .andExpect(content().string(containsString("\"objectKey\":\"images/demo.txt\"")));
    }

    /**
     * 固定返回对象内容的测试客户端。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private static final class StubStorageClient implements StorageClient {

        @Override
        public PutObjectResult put(StorageProfile profile, PutObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        @Override
        public PutObjectResult put(String profileId, PutObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void validate(StorageProfile profile) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void validate(String profileId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public StoredObject get(StorageProfile profile, GetObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        @Override
        public StoredObject get(String profileId, GetObjectRequest request) {
            return new StoredObject(
                request.objectKey(),
                new ByteArrayInputStream("hello-http".getBytes(StandardCharsets.UTF_8)),
                "hello-http".getBytes(StandardCharsets.UTF_8).length,
                "text/plain",
                Map.of("source", "demo")
            );
        }

        @Override
        public ListObjectsResult list(StorageProfile profile, ListObjectsRequest request) {
            throw new UnsupportedOperationException();
        }

        @Override
        public ListObjectsResult list(String profileId, ListObjectsRequest request) {
            return new ListObjectsResult(java.util.List.of(
                new ObjectMetadata("images/demo.txt", 5L, "text/plain", "demo-etag", Instant.parse("2026-05-18T00:00:00Z"), Map.of("source", "demo"))
            ));
        }

        @Override
        public void delete(StorageProfile profile, DeleteObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void delete(String profileId, DeleteObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean exists(StorageProfile profile, ExistsObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean exists(String profileId, ExistsObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        @Override
        public ObjectMetadata stat(StorageProfile profile, StatObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        @Override
        public ObjectMetadata stat(String profileId, StatObjectRequest request) {
            return new ObjectMetadata(
                request.objectKey(),
                "hello-http".getBytes(StandardCharsets.UTF_8).length,
                "text/plain",
                "demo-etag",
                Instant.parse("2026-05-18T00:00:00Z"),
                Map.of("source", "demo")
            );
        }
    }
}
