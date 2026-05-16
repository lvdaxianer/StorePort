package cc.lvdaxianerplus.storeport.testing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.lvdaxianerplus.storeport.core.exception.StorageConflictException;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidConfigException;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidRequestException;
import cc.lvdaxianerplus.storeport.core.exception.StorageNotFoundException;
import cc.lvdaxianerplus.storeport.core.model.ExistsObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.GetObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ObjectMetadata;
import cc.lvdaxianerplus.storeport.core.model.PutObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.StatObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.StoredObject;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * provider 共享契约测试基类。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public abstract class StorageProviderContract {

    /**
     * 获取测试上下文。
     *
     * @return 契约测试上下文
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    protected abstract StorageProviderContractContext context();

    /**
     * 验证对象可上传后再下载。
     *
     * @throws Exception 读取失败时抛出
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Test
    void shouldUploadAndDownloadObject() throws Exception {
        String objectKey = context().keyPrefix() + "/upload-download.txt";

        context().provider().put(context().validProfile(), new PutObjectRequest(
            objectKey,
            new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)),
            5L,
            "text/plain",
            Map.of("case", "contract"),
            true
        ));

        try (StoredObject object = context().provider().get(context().validProfile(), new GetObjectRequest(objectKey))) {
            assertEquals("hello", new String(object.content().readAllBytes(), StandardCharsets.UTF_8));
            assertEquals("text/plain", object.contentType());
            assertEquals("contract", object.metadata().get("case"));
        }
    }

    /**
     * 验证对象上传后可以获取元数据并判断存在。
     *
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Test
    void shouldStatUploadedObject() {
        String objectKey = context().keyPrefix() + "/stat.txt";

        context().provider().put(context().validProfile(), new PutObjectRequest(
            objectKey,
            new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)),
            5L,
            "text/plain",
            Map.of("source", "contract"),
            true
        ));

        ObjectMetadata metadata = context().provider().stat(context().validProfile(), new StatObjectRequest(objectKey));
        assertEquals(5L, metadata.contentLength());
        assertEquals("text/plain", metadata.contentType());
        assertEquals("contract", metadata.metadata().get("source"));
        assertTrue(context().provider().exists(context().validProfile(), new ExistsObjectRequest(objectKey)));
    }

    /**
     * 验证非法 profile 会被拒绝。
     *
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Test
    void shouldRejectInvalidProfile() {
        assertThrows(StorageInvalidConfigException.class, () ->
            context().provider().exists(context().invalidProfile(), new ExistsObjectRequest(context().keyPrefix() + "/bad.txt"))
        );
    }

    /**
     * 验证路径穿越会被拒绝。
     *
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Test
    void shouldRejectIllegalPathTraversal() {
        assertThrows(StorageInvalidRequestException.class, () ->
            context().provider().get(context().validProfile(), new GetObjectRequest("../escape.txt"))
        );
    }

    /**
     * 验证缺失对象会抛出不存在异常。
     *
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Test
    void shouldRaiseNotFoundForMissingObject() {
        assertThrows(StorageNotFoundException.class, () ->
            context().provider().get(context().validProfile(), new GetObjectRequest(context().keyPrefix() + "/missing.txt"))
        );
    }

    /**
     * 验证禁止覆盖时会返回冲突异常。
     *
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Test
    void shouldRejectOverwriteWhenDisabled() {
        String objectKey = context().keyPrefix() + "/overwrite.txt";

        context().provider().put(context().validProfile(), new PutObjectRequest(
            objectKey,
            new ByteArrayInputStream("first".getBytes(StandardCharsets.UTF_8)),
            5L,
            "text/plain",
            Map.of(),
            true
        ));

        assertThrows(StorageConflictException.class, () ->
            context().provider().put(context().validProfile(), new PutObjectRequest(
                objectKey,
                new ByteArrayInputStream("second".getBytes(StandardCharsets.UTF_8)),
                6L,
                "text/plain",
                Map.of(),
                false
            ))
        );
    }
}
