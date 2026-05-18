package cc.lvdaxianerplus.storeport.core;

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
 * 存储客户端主入口，负责向应用暴露统一存储能力。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public interface StorageClient {

    /**
     * 使用显式 profile 写入对象。
     *
     * @param profile 存储 profile，不能为空
     * @param request 写入请求，不能为空
     * @return 写入结果
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    PutObjectResult put(StorageProfile profile, PutObjectRequest request);

    /**
     * 使用 profileId 写入对象。
     *
     * @param profileId profile 标识，不能为空白
     * @param request 写入请求，不能为空
     * @return 写入结果
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    PutObjectResult put(String profileId, PutObjectRequest request);

    /**
     * 使用显式 profile 触发配置自检。
     *
     * @param profile 存储 profile，不能为空
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    void validate(StorageProfile profile);

    /**
     * 使用 profileId 解析后触发配置自检。
     *
     * @param profileId profile 标识，不能为空白
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    void validate(String profileId);

    /**
     * 使用显式 profile 读取对象。
     *
     * @param profile 存储 profile，不能为空
     * @param request 读取请求，不能为空
     * @return 对象结果，调用方负责关闭
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    StoredObject get(StorageProfile profile, GetObjectRequest request);

    /**
     * 使用 profileId 读取对象。
     *
     * @param profileId profile 标识，不能为空白
     * @param request 读取请求，不能为空
     * @return 对象结果，调用方负责关闭
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    StoredObject get(String profileId, GetObjectRequest request);

    /**
     * 使用显式 profile 列出对象元信息。
     *
     * @param profile 存储 profile，不能为空
     * @param request 列表请求，不能为空
     * @return 对象元信息列表
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    ListObjectsResult list(StorageProfile profile, ListObjectsRequest request);

    /**
     * 使用 profileId 列出对象元信息。
     *
     * @param profileId profile 标识，不能为空白
     * @param request 列表请求，不能为空
     * @return 对象元信息列表
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    ListObjectsResult list(String profileId, ListObjectsRequest request);

    /**
     * 使用显式 profile 删除对象。
     *
     * @param profile 存储 profile，不能为空
     * @param request 删除请求，不能为空
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    void delete(StorageProfile profile, DeleteObjectRequest request);

    /**
     * 使用 profileId 删除对象。
     *
     * @param profileId profile 标识，不能为空白
     * @param request 删除请求，不能为空
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    void delete(String profileId, DeleteObjectRequest request);

    /**
     * 使用显式 profile 判断对象是否存在。
     *
     * @param profile 存储 profile，不能为空
     * @param request 存在性请求，不能为空
     * @return true 表示存在，false 表示不存在
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    boolean exists(StorageProfile profile, ExistsObjectRequest request);

    /**
     * 使用 profileId 判断对象是否存在。
     *
     * @param profileId profile 标识，不能为空白
     * @param request 存在性请求，不能为空
     * @return true 表示存在，false 表示不存在
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    boolean exists(String profileId, ExistsObjectRequest request);

    /**
     * 使用显式 profile 获取对象元数据。
     *
     * @param profile 存储 profile，不能为空
     * @param request 元数据请求，不能为空
     * @return 对象元数据
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    ObjectMetadata stat(StorageProfile profile, StatObjectRequest request);

    /**
     * 使用 profileId 获取对象元数据。
     *
     * @param profileId profile 标识，不能为空白
     * @param request 元数据请求，不能为空
     * @return 对象元数据
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    ObjectMetadata stat(String profileId, StatObjectRequest request);
}
