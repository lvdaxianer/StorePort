package cc.lvdaxianerplus.storeport.core.model;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.immutableList;

import java.util.List;

/**
 * 对象列表查询结果。
 *
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
public record ListObjectsResult(
    List<ObjectMetadata> objects,
    List<String> commonPrefixes,
    String nextCursor,
    boolean truncated
) {

    /**
     * 创建列表结果并冻结对象集合。
     *
     * @param objects 对象元数据列表，可为空
     * @param commonPrefixes 子目录前缀列表，可为空
     * @param nextCursor 下一页游标，可为空
     * @param truncated 是否已截断
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public ListObjectsResult {
        objects = immutableList(objects);
        commonPrefixes = immutableList(commonPrefixes);
    }
}
