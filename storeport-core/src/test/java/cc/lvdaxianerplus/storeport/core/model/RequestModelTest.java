package cc.lvdaxianerplus.storeport.core.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.lvdaxianerplus.storeport.core.CredentialRef;
import cc.lvdaxianerplus.storeport.core.StorageCredentials;
import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * 请求模型测试。
 *
 * @author lvdaxianerplus
 * @date 2026-05-17
 */
class RequestModelTest {

    private static final String OBJECT_KEY = "images/a.png";
    private static final String CONTENT_TYPE_PNG = "image/png";

    /**
     * 验证负数内容长度会被拒绝。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNegativeContentLength() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            new PutObjectRequest(OBJECT_KEY, new ByteArrayInputStream(new byte[] {1}), -1L, CONTENT_TYPE_PNG, Map.of(), false)
        );

        assertEquals("contentLength must be greater than or equal to 0", error.getMessage());
    }

    /**
     * 验证元数据会被复制为不可变集合。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldCopyMetadataToImmutableMap() {
        PutObjectRequest request = new PutObjectRequest(
            OBJECT_KEY,
            new ByteArrayInputStream(new byte[] {1}),
            1L,
            CONTENT_TYPE_PNG,
            Map.of("k", "v"),
            false
        );

        assertEquals("v", request.metadata().get("k"));
        assertThrows(UnsupportedOperationException.class, () -> request.metadata().put("x", "y"));
    }

    /**
     * 验证空白内容类型会被归一化为空值。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldNormalizeBlankContentTypeInPutRequest() {
        PutObjectRequest request = new PutObjectRequest(
            OBJECT_KEY,
            new ByteArrayInputStream(new byte[] {1}),
            1L,
            " ",
            Map.of(),
            false
        );

        assertNull(request.contentType());
    }

    /**
     * 验证简单对象键请求会拒绝空白键。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectBlankObjectKeyAcrossSimpleRequests() {
        assertRejectsBlankObjectKey(() -> new DeleteObjectRequest(" "));
        assertRejectsBlankObjectKey(() -> new GetObjectRequest(" "));
        assertRejectsBlankObjectKey(() -> new ExistsObjectRequest(" "));
        assertRejectsBlankObjectKey(() -> new StatObjectRequest(" "));
    }

    /**
     * 验证写入结果会校验负数内容长度。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectNegativeContentLengthInPutResult() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            new PutObjectResult(OBJECT_KEY, "etag", -1L, CONTENT_TYPE_PNG)
        );

        assertEquals("contentLength must be greater than or equal to 0", error.getMessage());
    }

    /**
     * 验证结果模型会拒绝空白对象键。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectBlankObjectKeyInResultModels() {
        assertRejectsBlankObjectKey(() -> new PutObjectResult(" ", "etag", 1L, CONTENT_TYPE_PNG));
        assertRejectsBlankObjectKey(() -> new ObjectMetadata(" ", 1L, CONTENT_TYPE_PNG, "etag", Instant.now(), Map.of()));
    }

    /**
     * 验证对象元数据会复制属性并归一化可选文本。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldNormalizeAndFreezeObjectMetadata() {
        Map<String, String> mutableMetadata = new HashMap<>();
        mutableMetadata.put("k", "v");
        ObjectMetadata metadata = new ObjectMetadata(OBJECT_KEY, 1L, " ", " ", Instant.now(), mutableMetadata);

        mutableMetadata.put("k", "changed");
        assertNull(metadata.contentType());
        assertNull(metadata.etag());
        assertEquals("v", metadata.metadata().get("k"));
        assertThrows(UnsupportedOperationException.class, () -> metadata.metadata().put("x", "y"));
    }

    /**
     * 验证列表请求会规范化 prefix 并拒绝非法 limit。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldNormalizeListRequestAndRejectIllegalLimit() {
        ListObjectsRequest request = new ListObjectsRequest(" ", null, " ", " ", false);

        assertNull(request.prefix());
        assertNull(request.limit());
        assertNull(request.delimiter());
        assertNull(request.cursor());
        assertFalse(request.recursive());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            new ListObjectsRequest("images/", 0, null, null, false)
        );

        assertEquals("limit must be greater than 0", error.getMessage());
    }

    /**
     * 验证列表请求会规范化 delimiter 并拒绝非法值。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldNormalizeDelimiterAndRejectUnsupportedDelimiter() {
        ListObjectsRequest request = new ListObjectsRequest("images/", 10, "/", " ", true);

        assertEquals("/", request.delimiter());
        assertNull(request.cursor());
        assertTrue(request.recursive());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            new ListObjectsRequest("images/", 10, "-", null, false)
        );

        assertEquals("delimiter must be / when provided", error.getMessage());
    }

    /**
     * 验证未指定 delimiter 时不允许启用递归目录视图。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldRejectRecursiveWithoutDelimiter() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () ->
            new ListObjectsRequest("images/", 10, null, null, true)
        );

        assertEquals("recursive requires delimiter to be /", error.getMessage());
    }

    /**
     * 验证列表结果会复制为不可变列表。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Test
    void shouldFreezeListObjectsResult() {
        ListObjectsResult result = new ListObjectsResult(List.of(
            new ObjectMetadata(OBJECT_KEY, 1L, CONTENT_TYPE_PNG, "etag", Instant.now(), Map.of())
        ), List.of(), "images/b.png", true);

        assertEquals(1, result.objects().size());
        assertEquals(0, result.commonPrefixes().size());
        assertEquals("images/b.png", result.nextCursor());
        assertTrue(result.truncated());
        assertThrows(UnsupportedOperationException.class, () -> result.objects().add(
            new ObjectMetadata("other.txt", 1L, CONTENT_TYPE_PNG, "etag", Instant.now(), Map.of())
        ));
        assertThrows(UnsupportedOperationException.class, () -> result.commonPrefixes().add("images/"));
    }

    /**
     * 验证凭证模型会复制并冻结属性。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldFreezeCredentialAttributes() {
        Map<String, String> mutableAttributes = new HashMap<>();
        mutableAttributes.put("scope", "local");
        CredentialRef credentialRef = new CredentialRef("provider", "demo", mutableAttributes);
        StorageCredentials credentials = new StorageCredentials(mutableAttributes);

        mutableAttributes.put("scope", "changed");
        assertEquals("local", credentialRef.attributes().get("scope"));
        assertEquals("local", credentials.attributes().get("scope"));
        assertThrows(UnsupportedOperationException.class, () -> credentialRef.attributes().put("x", "y"));
        assertThrows(UnsupportedOperationException.class, () -> credentials.attributes().put("x", "y"));
    }

    /**
     * 验证凭证引用会拒绝空白必填字段。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectBlankCredentialRefFields() {
        IllegalArgumentException typeError = assertThrows(IllegalArgumentException.class, () ->
            new CredentialRef(" ", "demo", Map.of())
        );
        IllegalArgumentException valueError = assertThrows(IllegalArgumentException.class, () ->
            new CredentialRef("provider", " ", Map.of())
        );

        assertEquals("type must not be blank", typeError.getMessage());
        assertEquals("value must not be blank", valueError.getMessage());
    }

    /**
     * 验证空凭证属性会被规范化为空不可变映射。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldNormalizeNullCredentialAttributesToEmptyMap() {
        CredentialRef credentialRef = new CredentialRef("provider", "demo", null);
        StorageCredentials credentials = new StorageCredentials(null);

        assertNotNull(credentialRef.attributes());
        assertNotNull(credentials.attributes());
        assertEquals(Map.of(), credentialRef.attributes());
        assertEquals(Map.of(), credentials.attributes());
        assertThrows(UnsupportedOperationException.class, () -> credentialRef.attributes().put("x", "y"));
        assertThrows(UnsupportedOperationException.class, () -> credentials.attributes().put("x", "y"));
    }

    /**
     * 断言空白对象键会被拒绝。
     *
     * @param executable 待执行断言
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private static void assertRejectsBlankObjectKey(org.junit.jupiter.api.function.Executable executable) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, executable);

        assertEquals("objectKey must not be blank", error.getMessage());
    }
}
