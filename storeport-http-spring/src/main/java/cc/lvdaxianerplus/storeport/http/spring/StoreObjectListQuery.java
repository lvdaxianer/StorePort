package cc.lvdaxianerplus.storeport.http.spring;

import cc.lvdaxianerplus.storeport.core.model.ListObjectsRequest;

/**
 * 对象列表 HTTP 查询参数模型。
 *
 * @param prefix 对象键前缀
 * @param limit 返回上限
 * @param delimiter 目录分隔符
 * @param cursor 分页游标
 * @param recursive 是否递归展开目录
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
public record StoreObjectListQuery(
    String prefix,
    Integer limit,
    String delimiter,
    String cursor,
    Boolean recursive
) {

    /**
     * 转换为核心层列表请求。
     *
     * @return 核心层列表请求
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public ListObjectsRequest toRequest() {
        return new ListObjectsRequest(prefix, limit, delimiter, cursor, Boolean.TRUE.equals(recursive));
    }
}
