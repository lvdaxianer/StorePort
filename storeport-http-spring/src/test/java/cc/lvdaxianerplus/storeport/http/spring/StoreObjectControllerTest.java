package cc.lvdaxianerplus.storeport.http.spring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.lvdaxianerplus.storeport.core.StorageClient;
import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.exception.StorageNotFoundException;
import cc.lvdaxianerplus.storeport.core.exception.StorageOperationException;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * StoreObjectController 测试。
 *
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
class StoreObjectControllerTest {

    private static final String PROFILE_ID = "memory-dev";
    private static final String OBJECT_KEY = "images/logo.txt";
    private static final String ETAG = "\"demo-etag\"";
    private static final long LAST_MODIFIED = Instant.parse("2026-05-18T00:00:00Z").toEpochMilli();

    /**
     * 验证 GET 接口可返回对象内容与关键响应头。
     *
     * @throws Exception 读取响应体失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldReturnObjectContentForGetRequest() throws Exception {
        StoreObjectController controller = new StoreObjectController(new StubStorageClient());

        ResponseEntity<byte[]> response = controller.getObject(PROFILE_ID, OBJECT_KEY, null);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("text/plain", response.getHeaders().getContentType().toString());
        assertEquals(ETAG, response.getHeaders().getETag());
        assertEquals(LAST_MODIFIED, response.getHeaders().getLastModified());
        assertEquals("demo", response.getHeaders().getFirst("X-StorePort-Meta-source"));
        assertEquals("hello-http", new String(response.getBody(), StandardCharsets.UTF_8));
    }

    /**
     * 验证 HEAD 接口只返回头信息。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldReturnHeadersOnlyForHeadRequest() {
        StoreObjectController controller = new StoreObjectController(new StubStorageClient());

        ResponseEntity<Void> response = controller.headObject(PROFILE_ID, OBJECT_KEY, null);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("text/plain", response.getHeaders().getContentType().toString());
        assertEquals(ETAG, response.getHeaders().getETag());
        assertEquals(LAST_MODIFIED, response.getHeaders().getLastModified());
        assertNull(response.getBody());
    }

    /**
     * 验证缺失对象时控制器会向上抛出存储层异常。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldPropagateNotFoundWhenObjectMissing() {
        StoreObjectController controller = new StoreObjectController(new MissingStorageClient());

        StorageNotFoundException error = assertThrows(
            StorageNotFoundException.class,
            () -> controller.getObject(PROFILE_ID, OBJECT_KEY, null)
        );

        assertEquals("object not found: " + OBJECT_KEY, error.getMessage());
    }

    /**
     * 验证流式读取失败时控制器会包装为存储操作异常。
     *
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    @Test
    void shouldWrapStreamFailureAsStorageOperationException() {
        StoreObjectController controller = new StoreObjectController(new BrokenStreamStorageClient());

        StorageOperationException error = assertThrows(
            StorageOperationException.class,
            () -> controller.getObject(PROFILE_ID, OBJECT_KEY, null)
        );

        assertEquals("failed to stream object content: " + OBJECT_KEY, error.getMessage());
    }

    /**
     * 验证 GET 条件读取命中后返回 304。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldReturnNotModifiedForConditionalGet() {
        StoreObjectController controller = new StoreObjectController(new StubStorageClient());

        ResponseEntity<byte[]> response = controller.getObject(PROFILE_ID, OBJECT_KEY, ETAG);

        assertEquals(HttpStatus.NOT_MODIFIED, response.getStatusCode());
        assertEquals(ETAG, response.getHeaders().getETag());
        assertNull(response.getBody());
    }

    /**
     * 验证 HEAD 条件读取命中后返回 304。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldReturnNotModifiedForConditionalHead() {
        StoreObjectController controller = new StoreObjectController(new StubStorageClient());

        ResponseEntity<Void> response = controller.headObject(PROFILE_ID, OBJECT_KEY, ETAG);

        assertEquals(HttpStatus.NOT_MODIFIED, response.getStatusCode());
        assertEquals(ETAG, response.getHeaders().getETag());
        assertNull(response.getBody());
    }

    /**
     * 验证 metadata 接口可返回结构化元信息。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldReturnStructuredMetadataResponse() {
        StoreObjectController controller = new StoreObjectController(new StubStorageClient());

        ResponseEntity<StoreObjectMetadataResponse> response = controller.getObjectMetadata(PROFILE_ID, OBJECT_KEY);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(OBJECT_KEY, response.getBody().objectKey());
        assertEquals("text/plain", response.getBody().contentType());
        assertEquals("demo-etag", response.getBody().etag());
        assertEquals(LAST_MODIFIED, response.getBody().lastModified().toEpochMilli());
        assertEquals("demo", response.getBody().metadata().get("source"));
    }

    /**
     * 验证列表接口可返回结构化对象集合。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldReturnStructuredListResponse() {
        StoreObjectController controller = new StoreObjectController(new StubStorageClient());

        ResponseEntity<StoreObjectListResponse> response = controller.listObjects(
            PROFILE_ID,
            new StoreObjectListQuery("images/", 1, "/", null, false)
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().objects().size());
        assertEquals("images/demo.txt", response.getBody().objects().get(0).objectKey());
        assertEquals(1, response.getBody().commonPrefixes().size());
        assertEquals("images/nested/", response.getBody().commonPrefixes().get(0));
        assertTrue(response.getBody().truncated());
        assertEquals("images/nested/", response.getBody().nextCursor());
    }

    /**
     * 验证递归目录视图会返回展开对象列表。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldReturnExpandedObjectsForRecursiveDirectoryView() {
        StoreObjectController controller = new StoreObjectController(new StubStorageClient());

        ResponseEntity<StoreObjectListResponse> response = controller.listObjects(
            PROFILE_ID,
            new StoreObjectListQuery("images/", 10, "/", null, true)
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(2, response.getBody().objects().size());
        assertTrue(response.getBody().commonPrefixes().isEmpty());
    }

    /**
     * 返回固定对象的测试客户端。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private static class StubStorageClient implements StorageClient {

        /**
         * 当前测试不覆盖写入接口。
         *
         * @param profile 存储 profile
         * @param request 写入请求
         * @return 不返回
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        @Override
        public PutObjectResult put(StorageProfile profile, PutObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        /**
         * 当前测试不覆盖按 profileId 写入。
         *
         * @param profileId profile 标识
         * @param request 写入请求
         * @return 不返回
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        @Override
        public PutObjectResult put(String profileId, PutObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        /**
         * 当前测试不覆盖显式 profile 校验。
         *
         * @param profile 存储 profile
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        @Override
        public void validate(StorageProfile profile) {
            throw new UnsupportedOperationException();
        }

        /**
         * 当前测试不覆盖按 profileId 校验。
         *
         * @param profileId profile 标识
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        @Override
        public void validate(String profileId) {
            throw new UnsupportedOperationException();
        }

        /**
         * 当前测试不覆盖显式 profile 读取。
         *
         * @param profile 存储 profile
         * @param request 读取请求
         * @return 不返回
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        @Override
        public StoredObject get(StorageProfile profile, GetObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        /**
         * 返回固定对象内容。
         *
         * @param profileId profile 标识
         * @param request 读取请求
         * @return 固定对象
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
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

        /**
         * 返回固定对象列表。
         *
         * @param profile 显式 profile
         * @param request 列表请求
         * @return 固定列表
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        @Override
        public ListObjectsResult list(StorageProfile profile, ListObjectsRequest request) {
            throw new UnsupportedOperationException();
        }

        /**
         * 返回固定对象列表。
         *
         * @param profileId profile 标识
         * @param request 列表请求
         * @return 固定列表
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        @Override
        public ListObjectsResult list(String profileId, ListObjectsRequest request) {
            if (request.recursive()) {
                return new ListObjectsResult(
                    java.util.List.of(
                        new ObjectMetadata("images/demo.txt", 5L, "text/plain", "demo-etag", Instant.ofEpochMilli(LAST_MODIFIED), Map.of("source", "demo")),
                        new ObjectMetadata("images/nested/deep.txt", 9L, "text/plain", "deep-etag", Instant.ofEpochMilli(LAST_MODIFIED), Map.of("source", "demo"))
                    ),
                    java.util.List.of(),
                    null,
                    false
                );
            } else {
                return new ListObjectsResult(
                    java.util.List.of(
                        new ObjectMetadata("images/demo.txt", 5L, "text/plain", "demo-etag", Instant.ofEpochMilli(LAST_MODIFIED), Map.of("source", "demo"))
                    ),
                    java.util.List.of("images/nested/"),
                    "images/nested/",
                    true
                );
            }
        }

        /**
         * 当前测试不覆盖显式 profile 删除。
         *
         * @param profile 存储 profile
         * @param request 删除请求
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        @Override
        public void delete(StorageProfile profile, DeleteObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        /**
         * 当前测试不覆盖按 profileId 删除。
         *
         * @param profileId profile 标识
         * @param request 删除请求
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        @Override
        public void delete(String profileId, DeleteObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        /**
         * 当前测试不覆盖显式 profile exists。
         *
         * @param profile 存储 profile
         * @param request 存在性请求
         * @return 不返回
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        @Override
        public boolean exists(StorageProfile profile, ExistsObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        /**
         * 当前测试不覆盖按 profileId exists。
         *
         * @param profileId profile 标识
         * @param request 存在性请求
         * @return 不返回
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        @Override
        public boolean exists(String profileId, ExistsObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        /**
         * 当前测试不覆盖显式 profile stat。
         *
         * @param profile 存储 profile
         * @param request 元数据请求
         * @return 不返回
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        @Override
        public ObjectMetadata stat(StorageProfile profile, StatObjectRequest request) {
            throw new UnsupportedOperationException();
        }

        /**
         * 返回固定对象元数据。
         *
         * @param profileId profile 标识
         * @param request 元数据请求
         * @return 固定元数据
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        @Override
        public ObjectMetadata stat(String profileId, StatObjectRequest request) {
            return new ObjectMetadata(
                request.objectKey(),
                "hello-http".getBytes(StandardCharsets.UTF_8).length,
                "text/plain",
                "demo-etag",
                Instant.ofEpochMilli(LAST_MODIFIED),
                Map.of("source", "demo")
            );
        }
    }

    /**
     * 固定返回缺失对象异常的测试客户端。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private static final class MissingStorageClient extends StubStorageClient {

        /**
         * 返回缺失对象异常。
         *
         * @param profileId profile 标识
         * @param request 读取请求
         * @return 不返回
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        @Override
        public StoredObject get(String profileId, GetObjectRequest request) {
            throw new StorageNotFoundException("object not found: " + request.objectKey());
        }

        /**
         * stat 阶段即返回缺失对象异常，确保控制器不再自行吞掉 404。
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
         * 返回会在读取时抛出 IO 异常的对象流。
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
