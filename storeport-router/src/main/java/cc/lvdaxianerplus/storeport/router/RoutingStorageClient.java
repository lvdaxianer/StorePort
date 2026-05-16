package cc.lvdaxianerplus.storeport.router;

import cc.lvdaxianerplus.storeport.core.StorageClient;
import cc.lvdaxianerplus.storeport.core.StorageProfile;
import cc.lvdaxianerplus.storeport.core.StorageProfileResolver;
import cc.lvdaxianerplus.storeport.core.model.DeleteObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.ExistsObjectRequest;
import cc.lvdaxianerplus.storeport.core.model.GetObjectRequest;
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
        this.router = router;
        this.profileResolver = profileResolver;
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
        return router.route(profile).put(profile, request);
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
        return put(profileResolver.resolve(profileId), request);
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
        return router.route(profile).get(profile, request);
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
        return get(profileResolver.resolve(profileId), request);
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
        router.route(profile).delete(profile, request);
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
        delete(profileResolver.resolve(profileId), request);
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
        return router.route(profile).exists(profile, request);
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
        return exists(profileResolver.resolve(profileId), request);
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
        return router.route(profile).stat(profile, request);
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
        return stat(profileResolver.resolve(profileId), request);
    }
}
