package cc.lvdaxianerplus.storeport.provider.memory;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.immutableStringMap;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.normalizeOptionalText;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonNull;

import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProvider;
import cc.lvdaxianerplus.storeport.core.exception.StorageConflictException;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidConfigException;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidRequestException;
import cc.lvdaxianerplus.storeport.core.exception.StorageNotFoundException;
import cc.lvdaxianerplus.storeport.core.exception.StorageOperationException;
import cc.lvdaxianerplus.storeport.core.model.DeleteObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ExistsObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.GetObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ObjectMetadata;
import cc.lvdaxianerplus.storeport.core.model.PutObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.PutObjectResult;
import cc.lvdaxianerplus.storeport.core.model.StatObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.StoredObject;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 进程内内存 provider，适合测试、演示和轻量场景。
 *
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
public final class InMemoryStorageProvider implements StorageProvider {

    private static final String PROVIDER_TYPE = "memory";
    private static final String NAMESPACE_PROPERTY = "namespace";
    private static final String ETAG_PREFIX = "memory-etag-";

    private final ConcurrentHashMap<String, StoredEntry> entries = new ConcurrentHashMap<>();

    /**
     * 返回 provider 类型。
     *
     * @return 固定返回 memory
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Override
    public String getProviderType() {
        return PROVIDER_TYPE;
    }

    /**
     * 显式校验 memory profile。
     *
     * @param profile 存储 profile，不能为空
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Override
    public void validateProfile(StorageProfile profile) {
        requireProfile(profile);
        requireNamespace(profile);
    }

    /**
     * 写入对象到内存存储。
     *
     * @param profile 存储 profile，不能为空
     * @param request 写入请求，不能为空
     * @return 写入结果
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Override
    public PutObjectResult put(StorageProfile profile, PutObjectRequest request) {
        StorageProfile checkedProfile = requireProfile(profile);
        PutObjectRequest checkedRequest = requirePutRequest(request);
        String storageKey = storageKey(checkedProfile, checkedRequest.objectKey());

        try {
            byte[] contentBytes = checkedRequest.content().readAllBytes();
            StoredEntry newEntry = createStoredEntry(checkedRequest, contentBytes);
            StoredEntry previousEntry = entries.putIfAbsent(storageKey, newEntry);

            if (previousEntry == null) {
                return toPutResult(checkedRequest, newEntry);
            } else if (checkedRequest.overwrite()) {
                entries.put(storageKey, newEntry);
                return toPutResult(checkedRequest, newEntry);
            } else {
                throw new StorageConflictException("object already exists: " + checkedRequest.objectKey());
            }
        } catch (IOException error) {
            throw new StorageOperationException("failed to store object: " + checkedRequest.objectKey(), error);
        }
    }

    /**
     * 读取内存对象。
     *
     * @param profile 存储 profile，不能为空
     * @param request 读取请求，不能为空
     * @return 存储对象结果
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Override
    public StoredObject get(StorageProfile profile, GetObjectRequest request) {
        StorageProfile checkedProfile = requireProfile(profile);
        GetObjectRequest checkedRequest = requireGetRequest(request);
        StoredEntry entry = requireExistingEntry(storageKey(checkedProfile, checkedRequest.objectKey()), checkedRequest.objectKey());

        return new StoredObject(
            checkedRequest.objectKey(),
            new ByteArrayInputStream(entry.contentBytes()),
            entry.contentBytes().length,
            entry.contentType(),
            entry.metadata()
        );
    }

    /**
     * 删除内存对象。
     *
     * @param profile 存储 profile，不能为空
     * @param request 删除请求，不能为空
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Override
    public void delete(StorageProfile profile, DeleteObjectRequest request) {
        StorageProfile checkedProfile = requireProfile(profile);
        DeleteObjectRequest checkedRequest = requireDeleteRequest(request);
        entries.remove(storageKey(checkedProfile, checkedRequest.objectKey()));
    }

    /**
     * 判断内存对象是否存在。
     *
     * @param profile 存储 profile，不能为空
     * @param request 存在性请求，不能为空
     * @return true 表示存在，false 表示不存在
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Override
    public boolean exists(StorageProfile profile, ExistsObjectRequest request) {
        StorageProfile checkedProfile = requireProfile(profile);
        ExistsObjectRequest checkedRequest = requireExistsRequest(request);
        return entries.containsKey(storageKey(checkedProfile, checkedRequest.objectKey()));
    }

    /**
     * 获取内存对象元数据。
     *
     * @param profile 存储 profile，不能为空
     * @param request 元数据请求，不能为空
     * @return 对象元数据
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Override
    public ObjectMetadata stat(StorageProfile profile, StatObjectRequest request) {
        StorageProfile checkedProfile = requireProfile(profile);
        StatObjectRequest checkedRequest = requireStatRequest(request);
        StoredEntry entry = requireExistingEntry(storageKey(checkedProfile, checkedRequest.objectKey()), checkedRequest.objectKey());

        return new ObjectMetadata(
            checkedRequest.objectKey(),
            entry.contentBytes().length,
            entry.contentType(),
            entry.etag(),
            entry.lastModified(),
            entry.metadata()
        );
    }

    /**
     * 校验 profile 不能为空且配置可用。
     *
     * @param profile 存储 profile
     * @return 已校验 profile
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private StorageProfile requireProfile(StorageProfile profile) {
        StorageProfile checkedProfile = requireNonNull(profile, "profile");
        requireNamespace(checkedProfile);
        return checkedProfile;
    }

    /**
     * 校验并返回 namespace。
     *
     * @param profile 存储 profile
     * @return namespace 值
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private String requireNamespace(StorageProfile profile) {
        String namespace = profile.properties().get(NAMESPACE_PROPERTY);

        if (namespace == null || namespace.isBlank()) {
            throw new StorageInvalidConfigException("memory profile requires properties." + NAMESPACE_PROPERTY);
        } else {
            return namespace;
        }
    }

    /**
     * 校验写入请求不能为空。
     *
     * @param request 写入请求
     * @return 原始写入请求
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private PutObjectRequest requirePutRequest(PutObjectRequest request) {
        return requireNonNull(request, "request");
    }

    /**
     * 校验读取请求不能为空。
     *
     * @param request 读取请求
     * @return 原始读取请求
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private GetObjectRequest requireGetRequest(GetObjectRequest request) {
        return requireNonNull(request, "request");
    }

    /**
     * 校验删除请求不能为空。
     *
     * @param request 删除请求
     * @return 原始删除请求
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private DeleteObjectRequest requireDeleteRequest(DeleteObjectRequest request) {
        return requireNonNull(request, "request");
    }

    /**
     * 校验存在性请求不能为空。
     *
     * @param request 存在性请求
     * @return 原始存在性请求
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private ExistsObjectRequest requireExistsRequest(ExistsObjectRequest request) {
        return requireNonNull(request, "request");
    }

    /**
     * 校验元数据请求不能为空。
     *
     * @param request 元数据请求
     * @return 原始元数据请求
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private StatObjectRequest requireStatRequest(StatObjectRequest request) {
        return requireNonNull(request, "request");
    }

    /**
     * 构造隔离后的存储键。
     *
     * @param profile 存储 profile
     * @param objectKey 对象键
     * @return 隔离后的存储键
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private String storageKey(StorageProfile profile, String objectKey) {
        String checkedObjectKey = requireNonNull(objectKey, "objectKey");
        String namespace = requireNamespace(profile);

        if (checkedObjectKey.startsWith("/") || checkedObjectKey.contains("..")) {
            throw new StorageInvalidRequestException("objectKey must stay within virtual namespace");
        } else {
            return namespace + ":" + profile.bucket() + ":" + checkedObjectKey;
        }
    }

    /**
     * 创建内存存储条目。
     *
     * @param request 写入请求
     * @param contentBytes 对象内容
     * @return 内存条目
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private StoredEntry createStoredEntry(PutObjectRequest request, byte[] contentBytes) {
        return new StoredEntry(
            contentBytes.clone(),
            normalizeOptionalText(request.contentType()),
            immutableStringMap(request.metadata()),
            ETAG_PREFIX + contentBytes.length,
            Instant.now()
        );
    }

    /**
     * 将内存条目转换为写入结果。
     *
     * @param request 写入请求
     * @param entry 内存条目
     * @return 写入结果
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private PutObjectResult toPutResult(PutObjectRequest request, StoredEntry entry) {
        return new PutObjectResult(
            request.objectKey(),
            entry.etag(),
            entry.contentBytes().length,
            entry.contentType()
        );
    }

    /**
     * 获取必须存在的条目。
     *
     * @param storageKey 存储键
     * @param objectKey 对象键
     * @return 已存在条目
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private StoredEntry requireExistingEntry(String storageKey, String objectKey) {
        Optional<StoredEntry> entry = Optional.ofNullable(entries.get(storageKey));

        if (entry.isPresent()) {
            return entry.get();
        } else {
            throw new StorageNotFoundException("object not found: " + objectKey);
        }
    }

    /**
     * 内存对象条目。
     *
     * @param contentBytes 对象内容
     * @param contentType 内容类型
     * @param metadata 元数据
     * @param etag etag
     * @param lastModified 最后修改时间
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private record StoredEntry(
        byte[] contentBytes,
        String contentType,
        Map<String, String> metadata,
        String etag,
        Instant lastModified
    ) {
    }
}
