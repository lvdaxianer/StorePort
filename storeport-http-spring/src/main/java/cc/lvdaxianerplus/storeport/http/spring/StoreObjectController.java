package cc.lvdaxianerplus.storeport.http.spring;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonBlank;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonNull;

import cc.lvdaxianerplus.storeport.core.StorageClient;
import cc.lvdaxianerplus.storeport.core.exception.StorageNotFoundException;
import cc.lvdaxianerplus.storeport.core.model.GetObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ObjectMetadata;
import cc.lvdaxianerplus.storeport.core.model.StatObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.StoredObject;
import java.io.IOException;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 资源只读 HTTP 控制器。
 *
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
@RestController
@RequestMapping("/objects")
public final class StoreObjectController {

    private static final String METADATA_HEADER_PREFIX = "X-StorePort-Meta-";

    private final StorageClient storageClient;

    /**
     * 创建资源只读控制器。
     *
     * @param storageClient 存储客户端，不能为空
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public StoreObjectController(StorageClient storageClient) {
        this.storageClient = requireStorageClient(storageClient);
    }

    /**
     * 读取对象内容。
     *
     * @param profileId profile 标识
     * @param objectKey 对象键
     * @return HTTP 响应
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @GetMapping("/{profileId}")
    public ResponseEntity<byte[]> getObject(
        @PathVariable("profileId") String profileId,
        @RequestParam("objectKey") String objectKey
    ) {
        String checkedProfileId = requireProfileId(profileId);
        String checkedObjectKey = requireObjectKey(objectKey);

        try (StoredObject object = storageClient.get(checkedProfileId, new GetObjectRequest(checkedObjectKey))) {
            return ResponseEntity.ok()
                .headers(buildObjectHeaders(checkedProfileId, checkedObjectKey))
                .body(object.content().readAllBytes());
        } catch (StorageNotFoundException error) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        } catch (IOException error) {
            throw new IllegalStateException("failed to stream object content", error);
        }
    }

    /**
     * 读取对象头信息。
     *
     * @param profileId profile 标识
     * @param objectKey 对象键
     * @return HTTP 响应
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @RequestMapping(path = "/{profileId}", method = org.springframework.web.bind.annotation.RequestMethod.HEAD)
    public ResponseEntity<Void> headObject(
        @PathVariable("profileId") String profileId,
        @RequestParam("objectKey") String objectKey
    ) {
        String checkedProfileId = requireProfileId(profileId);
        String checkedObjectKey = requireObjectKey(objectKey);

        try {
            return ResponseEntity.ok()
                .headers(buildObjectHeaders(checkedProfileId, checkedObjectKey))
                .build();
        } catch (StorageNotFoundException error) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    /**
     * 构建对象响应头。
     *
     * @param profileId profile 标识
     * @param objectKey 对象键
     * @return 响应头
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private HttpHeaders buildObjectHeaders(String profileId, String objectKey) {
        ObjectMetadata metadata = storageClient.stat(profileId, new StatObjectRequest(objectKey));
        HttpHeaders headers = new HttpHeaders();

        writeContentHeaders(headers, metadata);
        writeMetadataHeaders(headers, metadata.metadata());
        return headers;
    }

    /**
     * 写入内容相关响应头。
     *
     * @param headers 响应头
     * @param metadata 对象元数据
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private void writeContentHeaders(HttpHeaders headers, ObjectMetadata metadata) {
        String contentType = metadata.contentType();

        if (contentType != null) {
            headers.setContentType(MediaType.parseMediaType(contentType));
        } else {
            // 内容类型缺失时保持 Spring 默认行为。
        }

        headers.setContentLength(metadata.contentLength());

        if (metadata.etag() != null) {
            headers.setETag("\"" + metadata.etag() + "\"");
        } else {
            // 缺失 etag 时不写入该响应头。
        }
    }

    /**
     * 写入自定义 metadata 响应头。
     *
     * @param headers 响应头
     * @param metadata 元数据
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private void writeMetadataHeaders(HttpHeaders headers, Map<String, String> metadata) {
        for (Map.Entry<String, String> entry : metadata.entrySet()) {
            headers.set(METADATA_HEADER_PREFIX + entry.getKey(), entry.getValue());
        }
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

    /**
     * 校验 profileId 不能为空白。
     *
     * @param profileId profile 标识
     * @return 原始 profileId
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private String requireProfileId(String profileId) {
        return requireNonBlank(profileId, "profileId");
    }

    /**
     * 校验 objectKey 不能为空白。
     *
     * @param objectKey 对象键
     * @return 原始对象键
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private String requireObjectKey(String objectKey) {
        return requireNonBlank(objectKey, "objectKey");
    }
}
