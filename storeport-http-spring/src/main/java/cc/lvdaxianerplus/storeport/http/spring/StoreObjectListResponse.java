package cc.lvdaxianerplus.storeport.http.spring;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.immutableList;

import java.util.List;

/**
 * 对象列表 HTTP 响应模型。
 *
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
public record StoreObjectListResponse(
    List<StoreObjectMetadataResponse> objects,
    List<String> commonPrefixes,
    String nextCursor,
    boolean truncated
) {

    /**
     * 创建列表响应并冻结结果集合。
     *
     * @param objects 对象元信息列表，可为空
     * @param commonPrefixes 子目录前缀列表，可为空
     * @param nextCursor 下一页游标，可为空
     * @param truncated 是否已截断
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public StoreObjectListResponse {
        objects = immutableList(objects);
        commonPrefixes = immutableList(commonPrefixes);
    }
}
