package cc.lvdaxianerplus.storeport.core.internal;

import cc.lvdaxianerplus.storeport.core.model.ListObjectsRequest;
import cc.lvdaxianerplus.storeport.core.model.ListObjectsResult;
import cc.lvdaxianerplus.storeport.core.model.ObjectMetadata;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;

/**
 * 对象列表结果分页工具，统一处理对象与目录前缀的混合排序和游标续读。
 *
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
public final class ListObjectsPagination {

    private static final int DEFAULT_PAGE_CAPACITY = 16;
    private static final String OPAQUE_CURSOR_PREFIX = "__storeport_cursor__:";

    /**
     * 禁止实例化工具类。
     *
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private ListObjectsPagination() {
        throw new IllegalStateException("ListObjectsPagination must not be instantiated");
    }

    /**
     * 对排序后的对象与目录前缀应用统一分页逻辑。
     *
     * @param objects 排序后的对象列表
     * @param commonPrefixes 排序后的目录前缀列表
     * @param request 列表请求
     * @return 分页后的对象列表结果
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public static ListObjectsResult paginate(
        List<ObjectMetadata> objects,
        List<String> commonPrefixes,
        ListObjectsRequest request
    ) {
        List<ListEntry> entries = mergeListEntries(objects, commonPrefixes);
        int startIndex = resolveStartIndex(entries, request.cursor());
        int endIndex = resolveEndIndex(entries, startIndex, request.limit());
        List<ObjectMetadata> pageObjects = new ArrayList<>(estimateListCapacity(request.limit()));
        List<String> pageCommonPrefixes = new ArrayList<>(estimateListCapacity(request.limit()));

        collectPageEntries(entries, startIndex, endIndex, pageObjects, pageCommonPrefixes);
        return new ListObjectsResult(
            pageObjects,
            pageCommonPrefixes,
            resolveNextCursor(entries, endIndex),
            endIndex < entries.size()
        );
    }

    /**
     * 估算分页结果集合初始容量。
     *
     * @param limit 请求限制
     * @return 建议容量
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public static int estimateListCapacity(Integer limit) {
        // limit 存在时按 limit 预估，否则使用保守默认值减少扩容。
        if (limit != null) {
            return limit;
        } else {
            return DEFAULT_PAGE_CAPACITY;
        }
    }

    /**
     * 合并对象与目录前缀为统一分页条目。
     *
     * @param objects 排序后的对象列表
     * @param commonPrefixes 排序后的目录前缀列表
     * @return 已排序展示条目
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private static List<ListEntry> mergeListEntries(List<ObjectMetadata> objects, List<String> commonPrefixes) {
        List<ListEntry> entries = new ArrayList<>(objects.size() + commonPrefixes.size());

        for (ObjectMetadata object : objects) {
            entries.add(ListEntry.object(object));
        }

        for (String commonPrefix : commonPrefixes) {
            entries.add(ListEntry.commonPrefix(commonPrefix));
        }

        entries.sort(Comparator.comparing(ListEntry::cursorValue).thenComparingInt(ListEntry::sortOrder));
        return entries;
    }

    /**
     * 解析分页起始位置。
     *
     * @param entries 展示条目
     * @param cursor 游标
     * @return 起始索引
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private static int resolveStartIndex(List<ListEntry> entries, String cursor) {
        if (cursor == null) {
            return 0;
        } else {
            CursorToken cursorToken = decodeCursorToken(cursor);

            if (cursorToken != null) {
                return resolveOpaqueStartIndex(entries, cursorToken);
            } else {
                return resolveLegacyStartIndex(entries, cursor);
            }
        }
    }

    /**
     * 基于旧版原始游标解析分页起始位置。
     *
     * @param entries 展示条目
     * @param cursor 原始对象键或目录前缀
     * @return 起始索引
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    private static int resolveLegacyStartIndex(List<ListEntry> entries, String cursor) {
        for (int index = 0; index < entries.size(); index++) {
            if (entries.get(index).cursorValue().compareTo(cursor) > 0) {
                return index;
            } else {
                // 当前条目未越过 cursor，继续查找下一项。
            }
        }

        return entries.size();
    }

    /**
     * 基于不透明游标解析分页起始位置。
     *
     * @param entries 展示条目
     * @param cursorToken 不透明游标令牌
     * @return 起始索引
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    private static int resolveOpaqueStartIndex(List<ListEntry> entries, CursorToken cursorToken) {
        for (int index = 0; index < entries.size(); index++) {
            if (compareEntry(entries.get(index), cursorToken) > 0) {
                return index;
            } else {
                // 当前条目仍在游标位置之前或等于游标位置，继续查找。
            }
        }

        return entries.size();
    }

    /**
     * 解析分页结束位置。
     *
     * @param entries 展示条目
     * @param startIndex 起始索引
     * @param limit 限制条数
     * @return 结束索引
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private static int resolveEndIndex(List<ListEntry> entries, int startIndex, Integer limit) {
        if (limit == null) {
            return entries.size();
        } else {
            return Math.min(entries.size(), startIndex + limit);
        }
    }

    /**
     * 收集分页窗口内的对象与目录前缀。
     *
     * @param entries 展示条目
     * @param startIndex 起始索引
     * @param endIndex 结束索引
     * @param pageObjects 分页对象结果
     * @param pageCommonPrefixes 分页目录结果
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private static void collectPageEntries(
        List<ListEntry> entries,
        int startIndex,
        int endIndex,
        List<ObjectMetadata> pageObjects,
        List<String> pageCommonPrefixes
    ) {
        for (int index = startIndex; index < endIndex; index++) {
            ListEntry entry = entries.get(index);

            if (entry.objectMetadata() != null) {
                pageObjects.add(entry.objectMetadata());
            } else {
                pageCommonPrefixes.add(entry.commonPrefix());
            }
        }
    }

    /**
     * 解析下一页游标。
     *
     * @param entries 展示条目
     * @param endIndex 当前页结束索引
     * @return 下一页游标；无下一页时返回空
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private static String resolveNextCursor(List<ListEntry> entries, int endIndex) {
        if (endIndex > 0 && endIndex < entries.size()) {
            ListEntry cursorEntry = entries.get(endIndex - 1);

            if (hasDuplicatedCursorValue(entries, endIndex - 1)) {
                return encodeCursorToken(cursorEntry);
            } else {
                return cursorEntry.cursorValue();
            }
        } else {
            return null;
        }
    }

    /**
     * 判断当前游标值是否存在同名条目。
     *
     * @param entries 展示条目
     * @param index 当前游标条目索引
     * @return true 表示存在同名条目，false 表示唯一
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    private static boolean hasDuplicatedCursorValue(List<ListEntry> entries, int index) {
        String cursorValue = entries.get(index).cursorValue();

        if (index > 0 && cursorValue.equals(entries.get(index - 1).cursorValue())) {
            return true;
        } else {
            return index + 1 < entries.size() && cursorValue.equals(entries.get(index + 1).cursorValue());
        }
    }

    /**
     * 对分页条目进行稳定比较。
     *
     * @param entry 展示条目
     * @param cursorToken 游标令牌
     * @return 负数表示条目位于游标之前，0 表示命中游标，正数表示位于游标之后
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    private static int compareEntry(ListEntry entry, CursorToken cursorToken) {
        int cursorValueCompare = entry.cursorValue().compareTo(cursorToken.cursorValue());

        if (cursorValueCompare != 0) {
            return cursorValueCompare;
        } else {
            return Integer.compare(entry.sortOrder(), cursorToken.sortOrder());
        }
    }

    /**
     * 将条目编码为不透明游标。
     *
     * @param entry 展示条目
     * @return 不透明游标字符串
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    private static String encodeCursorToken(ListEntry entry) {
        String serializedToken = new StringBuilder()
            .append(entry.sortOrder())
            .append('\n')
            .append(entry.cursorValue())
            .toString();

        return OPAQUE_CURSOR_PREFIX + Base64.getUrlEncoder().withoutPadding()
            .encodeToString(serializedToken.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 解码不透明游标；旧版原始游标或非法游标会返回空。
     *
     * @param cursor 游标字符串
     * @return 已解码令牌；无法解码时返回空
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    private static CursorToken decodeCursorToken(String cursor) {
        if (cursor.startsWith(OPAQUE_CURSOR_PREFIX)) {
            try {
                String encodedToken = cursor.substring(OPAQUE_CURSOR_PREFIX.length());
                String serializedToken = new String(
                    Base64.getUrlDecoder().decode(encodedToken),
                    StandardCharsets.UTF_8
                );
                int separatorIndex = serializedToken.indexOf('\n');

                if (separatorIndex > 0) {
                    int sortOrder = Integer.parseInt(serializedToken.substring(0, separatorIndex));
                    String cursorValue = serializedToken.substring(separatorIndex + 1);
                    return new CursorToken(sortOrder, cursorValue);
                } else {
                    return null;
                }
            } catch (IllegalArgumentException error) {
                return null;
            }
        } else {
            return null;
        }
    }

    /**
     * 统一分页展示条目。
     *
     * @param objectMetadata 对象元数据
     * @param commonPrefix 目录前缀
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private record ListEntry(
        ObjectMetadata objectMetadata,
        String commonPrefix
    ) {

        /**
         * 创建对象条目。
         *
         * @param metadata 对象元数据
         * @return 展示条目
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        private static ListEntry object(ObjectMetadata metadata) {
            return new ListEntry(metadata, null);
        }

        /**
         * 创建目录条目。
         *
         * @param prefix 目录前缀
         * @return 展示条目
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        private static ListEntry commonPrefix(String prefix) {
            return new ListEntry(null, prefix);
        }

        /**
         * 返回条目对应的游标值。
         *
         * @return 游标值
         * @author lvdaxianerplus
         * @date 2026-05-18
         */
        private String cursorValue() {
            if (objectMetadata != null) {
                return objectMetadata.objectKey();
            } else {
                return commonPrefix;
            }
        }

        /**
         * 返回分页排序使用的条目类型顺序。
         *
         * @return 对象条目为 0，目录条目为 1
         * @author lvdaxianerplus
         * @date 2026-05-19
         */
        private int sortOrder() {
            if (objectMetadata != null) {
                return 0;
            } else {
                return 1;
            }
        }
    }

    /**
     * 不透明游标解码结果。
     *
     * @param sortOrder 条目排序类型
     * @param cursorValue 原始游标值
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    private record CursorToken(
        int sortOrder,
        String cursorValue
    ) {
    }
}
