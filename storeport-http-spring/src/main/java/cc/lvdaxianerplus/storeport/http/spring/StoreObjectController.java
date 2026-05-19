package cc.lvdaxianerplus.storeport.http.spring;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonBlank;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonNull;

import cc.lvdaxianerplus.storeport.core.StorageClient;
import cc.lvdaxianerplus.storeport.core.exception.StorageNotFoundException;
import cc.lvdaxianerplus.storeport.core.model.GetObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ListObjectsResult;
import cc.lvdaxianerplus.storeport.core.model.ObjectMetadata;
import cc.lvdaxianerplus.storeport.core.model.StatObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.StoredObject;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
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
    private static final String ETAG_WILDCARD = "*";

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
        @RequestParam("objectKey") String objectKey,
        @RequestHeader(value = HttpHeaders.IF_NONE_MATCH, required = false) String ifNoneMatch
    ) {
        String checkedProfileId = requireProfileId(profileId);
        String checkedObjectKey = requireObjectKey(objectKey);

        try {
            ObjectMetadata metadata = loadObjectMetadata(checkedProfileId, checkedObjectKey);

            // 条件命中时直接返回 304，避免重复传输对象内容。
            if (isNotModified(ifNoneMatch, metadata)) {
                return ResponseEntity.status(HttpStatus.NOT_MODIFIED).headers(buildObjectHeaders(metadata)).build();
            } else {
                return buildObjectContentResponse(checkedProfileId, checkedObjectKey, metadata);
            }
        } catch (StorageNotFoundException error) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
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
        @RequestParam("objectKey") String objectKey,
        @RequestHeader(value = HttpHeaders.IF_NONE_MATCH, required = false) String ifNoneMatch
    ) {
        String checkedProfileId = requireProfileId(profileId);
        String checkedObjectKey = requireObjectKey(objectKey);

        try {
            ObjectMetadata metadata = loadObjectMetadata(checkedProfileId, checkedObjectKey);

            // 条件命中时只返回未修改状态与缓存相关响应头。
            if (isNotModified(ifNoneMatch, metadata)) {
                return ResponseEntity.status(HttpStatus.NOT_MODIFIED).headers(buildObjectHeaders(metadata)).build();
            } else {
                return ResponseEntity.ok().headers(buildObjectHeaders(metadata)).build();
            }
        } catch (StorageNotFoundException error) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    /**
     * 读取对象元信息。
     *
     * @param profileId profile 标识
     * @param objectKey 对象键
     * @return 元信息响应
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @GetMapping("/{profileId}/metadata")
    public ResponseEntity<StoreObjectMetadataResponse> getObjectMetadata(
        @PathVariable("profileId") String profileId,
        @RequestParam("objectKey") String objectKey
    ) {
        String checkedProfileId = requireProfileId(profileId);
        String checkedObjectKey = requireObjectKey(objectKey);

        try {
            return ResponseEntity.ok(toMetadataResponse(loadObjectMetadata(checkedProfileId, checkedObjectKey)));
        } catch (StorageNotFoundException error) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    /**
     * 列出对象元信息。
     *
     * @param profileId profile 标识
     * @param query 列表查询参数
     * @return 列表响应
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @GetMapping("/{profileId}/list")
    public ResponseEntity<StoreObjectListResponse> listObjects(
        @PathVariable("profileId") String profileId,
        @ModelAttribute StoreObjectListQuery query
    ) {
        String checkedProfileId = requireProfileId(profileId);
        ListObjectsResult result = storageClient.list(checkedProfileId, requireListQuery(query).toRequest());
        return ResponseEntity.ok(toListResponse(result));
    }

    /**
     * 读取对象元数据。
     *
     * @param profileId profile 标识
     * @param objectKey 对象键
     * @return 对象元数据
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private ObjectMetadata loadObjectMetadata(String profileId, String objectKey) {
        return storageClient.stat(profileId, new StatObjectRequest(objectKey));
    }

    /**
     * 校验列表查询参数对象不能为空。
     *
     * @param query 列表查询参数
     * @return 已校验查询参数
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private StoreObjectListQuery requireListQuery(StoreObjectListQuery query) {
        return requireNonNull(query, "query");
    }

    /**
     * 构建对象响应头。
     *
     * @param metadata 对象元数据
     * @return 响应头
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private HttpHeaders buildObjectHeaders(ObjectMetadata metadata) {
        HttpHeaders headers = new HttpHeaders();

        writeContentHeaders(headers, metadata);
        writeMetadataHeaders(headers, metadata.metadata());
        return headers;
    }

    /**
     * 构建对象内容响应。
     *
     * @param profileId profile 标识
     * @param objectKey 对象键
     * @param metadata 对象元数据
     * @return 对象内容响应
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private ResponseEntity<byte[]> buildObjectContentResponse(String profileId, String objectKey, ObjectMetadata metadata) {
        try (StoredObject object = storageClient.get(profileId, new GetObjectRequest(objectKey))) {
            return ResponseEntity.ok().headers(buildObjectHeaders(metadata)).body(object.content().readAllBytes());
        } catch (IOException error) {
            throw new IllegalStateException("failed to stream object content", error);
        }
    }

    /**
     * 转换元数据响应模型。
     *
     * @param metadata 对象元数据
     * @return HTTP 元信息响应
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private StoreObjectMetadataResponse toMetadataResponse(ObjectMetadata metadata) {
        return new StoreObjectMetadataResponse(
            metadata.objectKey(),
            metadata.contentLength(),
            metadata.contentType(),
            metadata.etag(),
            metadata.lastModified(),
            metadata.metadata()
        );
    }

    /**
     * 转换对象列表响应模型。
     *
     * @param result 对象列表结果
     * @return HTTP 列表响应
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private StoreObjectListResponse toListResponse(ListObjectsResult result) {
        List<StoreObjectMetadataResponse> objects = new ArrayList<>(result.objects().size());

        for (ObjectMetadata object : result.objects()) {
            objects.add(toMetadataResponse(object));
        }

        return new StoreObjectListResponse(objects, result.commonPrefixes(), result.nextCursor(), result.truncated());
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
        Instant lastModified = metadata.lastModified();

        // 内容类型存在时显式透传，缺失时保持框架默认行为。
        if (contentType != null) {
            headers.setContentType(MediaType.parseMediaType(contentType));
        } else {
            // 内容类型缺失时保持 Spring 默认行为。
        }

        headers.setContentLength(metadata.contentLength());

        // etag 存在时写入标准缓存头，缺失时避免输出空值。
        if (metadata.etag() != null) {
            headers.setETag(formatEtag(metadata.etag()));
        } else {
            // 缺失 etag 时不写入该响应头。
        }

        // 最后修改时间存在时透传，缺失时不输出该响应头。
        if (lastModified != null) {
            headers.setLastModified(lastModified.toEpochMilli());
        } else {
            // 缺失最后修改时间时不写入该响应头。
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
     * 判断当前请求是否命中未修改条件。
     *
     * @param ifNoneMatch 请求中的 If-None-Match 头
     * @param metadata 对象元数据
     * @return true 表示命中 304 条件，false 表示需要继续返回对象
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private boolean isNotModified(String ifNoneMatch, ObjectMetadata metadata) {
        String etag = metadata.etag();

        // 仅在请求头与对象 etag 同时存在时才参与条件命中判断。
        if (ifNoneMatch != null && etag != null) {
            return isEtagMatched(ifNoneMatch, formatEtag(etag));
        } else {
            return false;
        }
    }

    /**
     * 判断请求头中的 etag 是否命中当前对象。
     *
     * @param ifNoneMatch 请求头值
     * @param expectedEtag 当前对象 etag
     * @return true 表示命中，false 表示未命中
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private boolean isEtagMatched(String ifNoneMatch, String expectedEtag) {
        String[] candidates = ifNoneMatch.split(",");

        for (String candidate : candidates) {
            String normalizedCandidate = candidate.trim();

            // 通配符或精确 etag 命中时都视为未修改。
            if (ETAG_WILDCARD.equals(normalizedCandidate) || expectedEtag.equals(normalizedCandidate)) {
                return true;
            } else {
                // 当前候选未命中时继续检查剩余 etag。
            }
        }

        return false;
    }

    /**
     * 格式化标准 HTTP etag。
     *
     * @param etag 原始 etag
     * @return 带双引号的标准 etag
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private String formatEtag(String etag) {
        return "\"" + etag + "\"";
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
