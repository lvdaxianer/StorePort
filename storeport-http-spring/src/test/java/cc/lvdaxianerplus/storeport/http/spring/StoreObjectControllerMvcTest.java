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
        MockMvc mockMvc = createMockMvc();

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
        MockMvc mockMvc = createMockMvc();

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
        MockMvc mockMvc = createMockMvc();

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
        MockMvc mockMvc = createMockMvc();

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
        MockMvc mockMvc = createMockMvc();

        mockMvc.perform(get("/objects/{profileId}/list", PROFILE_ID).param("prefix", "images/").param("limit", "1").param("delimiter", "/").param("cursor", "images/a.txt").param("recursive", "false"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("\"objects\"")))
            .andExpect(content().string(containsString("\"objectKey\":\"images/demo.txt\"")))
            .andExpect(content().string(containsString("\"commonPrefixes\":[\"images/nested/\"]")))
            .andExpect(content().string(containsString("\"nextCursor\":\"images/nested/\"")))
            .andExpect(content().string(containsString("\"truncated\":true")));
    }

    /**
     * 验证递归目录视图路由可返回展开对象列表。
     *
     * @throws Exception MVC 调用失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldServeRecursiveListRouteThroughMvc() throws Exception {
        MockMvc mockMvc = createMockMvc();

        mockMvc.perform(get("/objects/{profileId}/list", PROFILE_ID).param("prefix", "images/").param("limit", "10").param("delimiter", "/").param("recursive", "true"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("\"objectKey\":\"images/demo.txt\"")))
            .andExpect(content().string(containsString("\"objectKey\":\"images/nested/deep.txt\"")))
            .andExpect(content().string(containsString("\"commonPrefixes\":[]")))
            .andExpect(content().string(containsString("\"truncated\":false")));
    }

    /**
     * 验证非法 delimiter 会返回统一 400 错误响应。
     *
     * @throws Exception MVC 调用失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldReturnBadRequestForInvalidDelimiter() throws Exception {
        MockMvc mockMvc = createMockMvc();

        mockMvc.perform(get("/objects/{profileId}/list", PROFILE_ID).param("delimiter", "-"))
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("\"code\":\"INVALID_REQUEST\"")))
            .andExpect(content().string(containsString("\"message\":\"delimiter must be / when provided\"")))
            .andExpect(content().string(containsString("\"status\":400")))
            .andExpect(content().string(containsString("\"path\":\"/objects/" + PROFILE_ID + "/list\"")))
            .andExpect(content().string(containsString("\"timestamp\"")));
    }

    /**
     * 验证非法 limit 会返回统一 400 错误响应。
     *
     * @throws Exception MVC 调用失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldReturnBadRequestForInvalidLimit() throws Exception {
        MockMvc mockMvc = createMockMvc();

        mockMvc.perform(get("/objects/{profileId}/list", PROFILE_ID).param("limit", "0"))
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("\"code\":\"INVALID_REQUEST\"")))
            .andExpect(content().string(containsString("\"message\":\"limit must be greater than 0\"")))
            .andExpect(content().string(containsString("\"status\":400")))
            .andExpect(content().string(containsString("\"path\":\"/objects/" + PROFILE_ID + "/list\"")))
            .andExpect(content().string(containsString("\"timestamp\"")));
    }

    /**
     * 验证 limit 格式错误会返回统一 400 错误响应。
     *
     * @throws Exception MVC 调用失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldReturnBadRequestForInvalidLimitFormat() throws Exception {
        MockMvc mockMvc = createMockMvc();

        mockMvc.perform(get("/objects/{profileId}/list", PROFILE_ID).param("limit", "abc"))
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("\"code\":\"INVALID_REQUEST\"")))
            .andExpect(content().string(containsString("\"message\":\"limit has invalid format\"")))
            .andExpect(content().string(containsString("\"status\":400")))
            .andExpect(content().string(containsString("\"path\":\"/objects/" + PROFILE_ID + "/list\"")))
            .andExpect(content().string(containsString("\"timestamp\"")));
    }

    /**
     * 验证 recursive 格式错误会返回统一 400 错误响应。
     *
     * @throws Exception MVC 调用失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldReturnBadRequestForInvalidRecursiveFormat() throws Exception {
        MockMvc mockMvc = createMockMvc();

        mockMvc.perform(get("/objects/{profileId}/list", PROFILE_ID).param("recursive", "abc"))
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("\"code\":\"INVALID_REQUEST\"")))
            .andExpect(content().string(containsString("\"message\":\"recursive has invalid format\"")))
            .andExpect(content().string(containsString("\"status\":400")))
            .andExpect(content().string(containsString("\"path\":\"/objects/" + PROFILE_ID + "/list\"")))
            .andExpect(content().string(containsString("\"timestamp\"")));
    }

    /**
     * 验证 recursive 缺少 delimiter 时会返回统一 400 错误响应。
     *
     * @throws Exception MVC 调用失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldReturnBadRequestWhenRecursiveMissingDelimiter() throws Exception {
        MockMvc mockMvc = createMockMvc();

        mockMvc.perform(get("/objects/{profileId}/list", PROFILE_ID).param("recursive", "true"))
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("\"code\":\"INVALID_REQUEST\"")))
            .andExpect(content().string(containsString("\"message\":\"recursive requires delimiter to be /\"")))
            .andExpect(content().string(containsString("\"status\":400")))
            .andExpect(content().string(containsString("\"path\":\"/objects/" + PROFILE_ID + "/list\"")))
            .andExpect(content().string(containsString("\"timestamp\"")));
    }

    /**
     * 验证缺失 objectKey 会返回统一 400 错误响应。
     *
     * @throws Exception MVC 调用失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldReturnBadRequestForMissingObjectKey() throws Exception {
        MockMvc mockMvc = createMockMvc();

        mockMvc.perform(get("/objects/{profileId}", PROFILE_ID))
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("\"code\":\"INVALID_REQUEST\"")))
            .andExpect(content().string(containsString("\"message\":\"objectKey must not be null\"")))
            .andExpect(content().string(containsString("\"status\":400")))
            .andExpect(content().string(containsString("\"path\":\"/objects/" + PROFILE_ID + "\"")))
            .andExpect(content().string(containsString("\"timestamp\"")));
    }

    /**
     * 验证缺失对象会返回统一 404 错误响应。
     *
     * @throws Exception MVC 调用失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    @Test
    void shouldReturnUnifiedNotFoundForMissingObject() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new StoreObjectController(new MissingStorageClient()))
            .setControllerAdvice(new StorePortHttpExceptionHandler())
            .build();

        mockMvc.perform(get("/objects/{profileId}", PROFILE_ID).param("objectKey", OBJECT_KEY))
            .andExpect(status().isNotFound())
            .andExpect(content().string(containsString("\"code\":\"NOT_FOUND\"")))
            .andExpect(content().string(containsString("\"message\":\"object not found: " + OBJECT_KEY + "\"")))
            .andExpect(content().string(containsString("\"status\":404")))
            .andExpect(content().string(containsString("\"path\":\"/objects/" + PROFILE_ID + "\"")))
            .andExpect(content().string(containsString("\"timestamp\"")));
    }

    /**
     * 验证对象流读取失败会返回统一 500 错误响应。
     *
     * @throws Exception MVC 调用失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    @Test
    void shouldReturnUnifiedInternalServerErrorWhenStreamFails() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new StoreObjectController(new BrokenStreamStorageClient()))
            .setControllerAdvice(new StorePortHttpExceptionHandler())
            .build();

        mockMvc.perform(get("/objects/{profileId}", PROFILE_ID).param("objectKey", OBJECT_KEY))
            .andExpect(status().isInternalServerError())
            .andExpect(content().string(containsString("\"code\":\"OPERATION_FAILED\"")))
            .andExpect(content().string(containsString("\"message\":\"failed to stream object content: " + OBJECT_KEY + "\"")))
            .andExpect(content().string(containsString("\"status\":500")))
            .andExpect(content().string(containsString("\"path\":\"/objects/" + PROFILE_ID + "\"")))
            .andExpect(content().string(containsString("\"timestamp\"")));
    }

    /**
     * 创建包含异常映射的 MockMvc。
     *
     * @return MockMvc 实例
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private MockMvc createMockMvc() {
        return MockMvcBuilders.standaloneSetup(new StoreObjectController(new StubStorageClient()))
            .setControllerAdvice(new StorePortHttpExceptionHandler())
            .build();
    }

    /**
     * 固定返回对象内容的测试客户端。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private static class StubStorageClient implements StorageClient {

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
            if (request.recursive()) {
                return new ListObjectsResult(
                    java.util.List.of(
                        new ObjectMetadata("images/demo.txt", 5L, "text/plain", "demo-etag", Instant.parse("2026-05-18T00:00:00Z"), Map.of("source", "demo")),
                        new ObjectMetadata("images/nested/deep.txt", 9L, "text/plain", "deep-etag", Instant.parse("2026-05-18T00:00:00Z"), Map.of("source", "demo"))
                    ),
                    java.util.List.of(),
                    null,
                    false
                );
            } else {
                return new ListObjectsResult(
                    java.util.List.of(
                        new ObjectMetadata("images/demo.txt", 5L, "text/plain", "demo-etag", Instant.parse("2026-05-18T00:00:00Z"), Map.of("source", "demo"))
                    ),
                    java.util.List.of("images/nested/"),
                    "images/nested/",
                    true
                );
            }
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

    /**
     * 固定返回缺失对象异常的测试客户端。
     *
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    private static final class MissingStorageClient extends StubStorageClient {

        /**
         * stat 阶段直接返回缺失异常。
         *
         * @param profileId profile 标识
         * @param request 元数据请求
         * @return 不返回
         * @author lvdaxianerplus
         * @date 2026-05-19
         */
        @Override
        public ObjectMetadata stat(String profileId, StatObjectRequest request) {
            throw new StorageNotFoundException("object not found: " + request.objectKey());
        }
    }

    /**
     * 固定返回损坏输入流的测试客户端。
     *
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    private static final class BrokenStreamStorageClient extends StubStorageClient {

        /**
         * 返回会在读取时失败的对象内容。
         *
         * @param profileId profile 标识
         * @param request 读取请求
         * @return 损坏对象
         * @author lvdaxianerplus
         * @date 2026-05-19
         */
        @Override
        public StoredObject get(String profileId, GetObjectRequest request) {
            return new StoredObject(
                request.objectKey(),
                new java.io.InputStream() {
                    @Override
                    public int read() throws java.io.IOException {
                        throw new java.io.IOException("broken stream");
                    }
                },
                1L,
                "text/plain",
                Map.of("source", "demo")
            );
        }
    }
}
