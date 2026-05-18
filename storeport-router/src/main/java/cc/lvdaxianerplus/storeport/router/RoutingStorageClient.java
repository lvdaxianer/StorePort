package cc.lvdaxianerplus.storeport.router;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonBlank;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonNull;

import cc.lvdaxianerplus.storeport.core.StorageClient;
import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProfileResolver;
import cc.lvdaxianerplus.storeport.core.exception.StorageProfileNotFoundException;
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

/**
 * 基于 router 和 profileResolver 的默认客户端实现。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public final class RoutingStorageClient implements StorageClient {

    private final StorageRouter router;
    private final StorageProfileResolver profileResolver;

    /**
     * 创建路由客户端。
     *
     * @param router 存储路由器，不能为空
     * @param profileResolver profile 解析器，不能为空
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public RoutingStorageClient(StorageRouter router, StorageProfileResolver profileResolver) {
        this.router = requireRouter(router);
        this.profileResolver = requireProfileResolver(profileResolver);
    }

    /**
     * 使用显式 profile 写入对象。
     *
     * @param profile 存储 profile，不能为空
     * @param request 写入请求，不能为空
     * @return 写入结果
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Override
    public PutObjectResult put(StorageProfile profile, PutObjectRequest request) {
        StorageProfile checkedProfile = requireProfile(profile);
        PutObjectRequest checkedRequest = requirePutRequest(request);
        return router.route(checkedProfile).put(checkedProfile, checkedRequest);
    }

    /**
     * 使用 profileId 写入对象。
     *
     * @param profileId profile 标识，不能为空白
     * @param request 写入请求，不能为空
     * @return 写入结果
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Override
    public PutObjectResult put(String profileId, PutObjectRequest request) {
        String checkedProfileId = requireProfileId(profileId);
        PutObjectRequest checkedRequest = requirePutRequest(request);
        return put(resolveProfileById(checkedProfileId), checkedRequest);
    }

    /**
     * 使用显式 profile 触发配置自检。
     *
     * @param profile 存储 profile，不能为空
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Override
    public void validate(StorageProfile profile) {
        StorageProfile checkedProfile = requireProfile(profile);
        router.validate(checkedProfile);
    }

    /**
     * 使用 profileId 解析后触发配置自检。
     *
     * @param profileId profile 标识，不能为空白
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    @Override
    public void validate(String profileId) {
        String checkedProfileId = requireProfileId(profileId);
        validate(resolveProfileById(checkedProfileId));
    }

    /**
     * 使用显式 profile 读取对象。
     *
     * @param profile 存储 profile，不能为空
     * @param request 读取请求，不能为空
     * @return 对象结果
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Override
    public StoredObject get(StorageProfile profile, GetObjectRequest request) {
        StorageProfile checkedProfile = requireProfile(profile);
        GetObjectRequest checkedRequest = requireGetRequest(request);
        return router.route(checkedProfile).get(checkedProfile, checkedRequest);
    }

    /**
     * 使用 profileId 读取对象。
     *
     * @param profileId profile 标识，不能为空白
     * @param request 读取请求，不能为空
     * @return 对象结果
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Override
    public StoredObject get(String profileId, GetObjectRequest request) {
        String checkedProfileId = requireProfileId(profileId);
        GetObjectRequest checkedRequest = requireGetRequest(request);
        return get(resolveProfileById(checkedProfileId), checkedRequest);
    }

    /**
     * 使用显式 profile 列出对象元信息。
     *
     * @param profile 存储 profile，不能为空
     * @param request 列表请求，不能为空
     * @return 对象元信息列表
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Override
    public ListObjectsResult list(StorageProfile profile, ListObjectsRequest request) {
        StorageProfile checkedProfile = requireProfile(profile);
        ListObjectsRequest checkedRequest = requireListRequest(request);
        return router.route(checkedProfile).list(checkedProfile, checkedRequest);
    }

    /**
     * 使用 profileId 列出对象元信息。
     *
     * @param profileId profile 标识，不能为空白
     * @param request 列表请求，不能为空
     * @return 对象元信息列表
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @Override
    public ListObjectsResult list(String profileId, ListObjectsRequest request) {
        String checkedProfileId = requireProfileId(profileId);
        ListObjectsRequest checkedRequest = requireListRequest(request);
        return list(resolveProfileById(checkedProfileId), checkedRequest);
    }

    /**
     * 使用显式 profile 删除对象。
     *
     * @param profile 存储 profile，不能为空
     * @param request 删除请求，不能为空
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Override
    public void delete(StorageProfile profile, DeleteObjectRequest request) {
        StorageProfile checkedProfile = requireProfile(profile);
        DeleteObjectRequest checkedRequest = requireDeleteRequest(request);
        router.route(checkedProfile).delete(checkedProfile, checkedRequest);
    }

    /**
     * 使用 profileId 删除对象。
     *
     * @param profileId profile 标识，不能为空白
     * @param request 删除请求，不能为空
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Override
    public void delete(String profileId, DeleteObjectRequest request) {
        String checkedProfileId = requireProfileId(profileId);
        DeleteObjectRequest checkedRequest = requireDeleteRequest(request);
        delete(resolveProfileById(checkedProfileId), checkedRequest);
    }

    /**
     * 使用显式 profile 判断对象是否存在。
     *
     * @param profile 存储 profile，不能为空
     * @param request 存在性请求，不能为空
     * @return true 表示存在，false 表示不存在
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Override
    public boolean exists(StorageProfile profile, ExistsObjectRequest request) {
        StorageProfile checkedProfile = requireProfile(profile);
        ExistsObjectRequest checkedRequest = requireExistsRequest(request);
        return router.route(checkedProfile).exists(checkedProfile, checkedRequest);
    }

    /**
     * 使用 profileId 判断对象是否存在。
     *
     * @param profileId profile 标识，不能为空白
     * @param request 存在性请求，不能为空
     * @return true 表示存在，false 表示不存在
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Override
    public boolean exists(String profileId, ExistsObjectRequest request) {
        String checkedProfileId = requireProfileId(profileId);
        ExistsObjectRequest checkedRequest = requireExistsRequest(request);
        return exists(resolveProfileById(checkedProfileId), checkedRequest);
    }

    /**
     * 使用显式 profile 获取对象元数据。
     *
     * @param profile 存储 profile，不能为空
     * @param request 元数据请求，不能为空
     * @return 对象元数据
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Override
    public ObjectMetadata stat(StorageProfile profile, StatObjectRequest request) {
        StorageProfile checkedProfile = requireProfile(profile);
        StatObjectRequest checkedRequest = requireStatRequest(request);
        return router.route(checkedProfile).stat(checkedProfile, checkedRequest);
    }

    /**
     * 使用 profileId 获取对象元数据。
     *
     * @param profileId profile 标识，不能为空白
     * @param request 元数据请求，不能为空
     * @return 对象元数据
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    @Override
    public ObjectMetadata stat(String profileId, StatObjectRequest request) {
        String checkedProfileId = requireProfileId(profileId);
        StatObjectRequest checkedRequest = requireStatRequest(request);
        return stat(resolveProfileById(checkedProfileId), checkedRequest);
    }

    /**
     * 解析 profileId 对应的 profile。
     *
     * @param profileId profile 标识
     * @return 非空 profile
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StorageProfile resolveProfile(String profileId) {
        return resolveProfileById(requireProfileId(profileId));
    }

    /**
     * 按已校验的 profileId 解析 profile。
     *
     * @param checkedProfileId 已校验的 profile 标识
     * @return 非空 profile
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StorageProfile resolveProfileById(String checkedProfileId) {
        StorageProfile resolvedProfile = profileResolver.resolve(checkedProfileId);

        // 解析器未命中 profile 时统一抛出领域异常，避免向上暴露底层空值校验细节。
        if (resolvedProfile == null) {
            throw new StorageProfileNotFoundException("profile not found: " + checkedProfileId);
        } else {
            return resolvedProfile;
        }
    }

    /**
     * 校验路由器不能为空。
     *
     * @param router 存储路由器
     * @return 原始路由器
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StorageRouter requireRouter(StorageRouter router) {
        return requireNonNull(router, "router");
    }

    /**
     * 校验 profile 解析器不能为空。
     *
     * @param profileResolver profile 解析器
     * @return 原始解析器
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StorageProfileResolver requireProfileResolver(StorageProfileResolver profileResolver) {
        return requireNonNull(profileResolver, "profileResolver");
    }

    /**
     * 校验 profile 不能为空。
     *
     * @param profile 存储 profile
     * @return 原始 profile
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private StorageProfile requireProfile(StorageProfile profile) {
        return requireNonNull(profile, "profile");
    }

    /**
     * 校验 profileId 不能为空白。
     *
     * @param profileId profile 标识
     * @return 原始 profileId
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    private String requireProfileId(String profileId) {
        return requireNonBlank(profileId, "profileId");
    }

    /**
     * 校验写入请求不能为空。
     *
     * @param request 写入请求
     * @return 原始写入请求
     * @author lvdaxianerplus
     * @date 2026-05-17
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
     * @date 2026-05-17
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
     * @date 2026-05-17
     */
    private DeleteObjectRequest requireDeleteRequest(DeleteObjectRequest request) {
        return requireNonNull(request, "request");
    }

    /**
     * 校验列表请求不能为空。
     *
     * @param request 列表请求
     * @return 原始列表请求
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private ListObjectsRequest requireListRequest(ListObjectsRequest request) {
        return requireNonNull(request, "request");
    }

    /**
     * 校验存在性请求不能为空。
     *
     * @param request 存在性请求
     * @return 原始存在性请求
     * @author lvdaxianerplus
     * @date 2026-05-17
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
     * @date 2026-05-17
     */
    private StatObjectRequest requireStatRequest(StatObjectRequest request) {
        return requireNonNull(request, "request");
    }
}
