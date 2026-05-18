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
 * 存储 provider 契约，负责对接具体后端。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public interface StorageProvider {

    /**
     * 获取 provider 类型标识。
     *
     * @return provider 类型
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    String getProviderType();

    /**
     * 显式校验 provider 所需的 profile 配置。
     *
     * @param profile 存储 profile，允许由具体 provider 自行决定校验强度
     * @author lvdaxianerplus
     * @date 2026-05-17
     */
    default void validateProfile(StorageProfile profile) {
        if (profile == null) {
            // 默认实现保持无副作用，兼容尚未声明自检规则的 provider。
        } else {
            // 显式保留非空分支，说明默认策略同样不做额外处理。
        }
    }

    /**
     * 写入对象。
     *
     * @param profile 存储 profile，不能为空
     * @param request 写入请求，不能为空
     * @return 写入结果
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    PutObjectResult put(StorageProfile profile, PutObjectRequest request);

    /**
     * 读取对象。
     *
     * @param profile 存储 profile，不能为空
     * @param request 读取请求，不能为空
     * @return 存储对象，调用方负责关闭
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    StoredObject get(StorageProfile profile, GetObjectRequest request);

    /**
     * 列出对象元信息。
     *
     * @param profile 存储 profile，不能为空
     * @param request 列表请求，不能为空
     * @return 对象元信息列表
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    ListObjectsResult list(StorageProfile profile, ListObjectsRequest request);

    /**
     * 删除对象。
     *
     * @param profile 存储 profile，不能为空
     * @param request 删除请求，不能为空
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    void delete(StorageProfile profile, DeleteObjectRequest request);

    /**
     * 判断对象是否存在。
     *
     * @param profile 存储 profile，不能为空
     * @param request 存在性请求，不能为空
     * @return true 表示存在，false 表示不存在
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    boolean exists(StorageProfile profile, ExistsObjectRequest request);

    /**
     * 获取对象元数据。
     *
     * @param profile 存储 profile，不能为空
     * @param request 元数据请求，不能为空
     * @return 对象元数据
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    ObjectMetadata stat(StorageProfile profile, StatObjectRequest request);
}
