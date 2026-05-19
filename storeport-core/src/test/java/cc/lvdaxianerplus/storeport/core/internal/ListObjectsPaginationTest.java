package cc.lvdaxianerplus.storeport.core.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.lvdaxianerplus.storeport.core.model.ListObjectsRequest;
import cc.lvdaxianerplus.storeport.core.model.ListObjectsResult;
import cc.lvdaxianerplus.storeport.core.model.ObjectMetadata;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * ListObjectsPagination 测试。
 *
 * @author lvdaxianerplus
 * @date 2026-05-19
 */
class ListObjectsPaginationTest {

    /**
     * 验证对象键与目录前缀同名时，分页游标不会跳过后续目录条目。
     *
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    @Test
    void shouldReturnOpaqueCursorWhenObjectKeyMatchesCommonPrefix() {
        ObjectMetadata objectMetadata = new ObjectMetadata(
            "images/nested/",
            1L,
            "text/plain",
            "etag",
            Instant.parse("2026-05-19T00:00:00Z"),
            Map.of()
        );
        ListObjectsResult firstPage = ListObjectsPagination.paginate(
            List.of(objectMetadata),
            List.of("images/nested/"),
            new ListObjectsRequest("images/", 1, "/", null, false)
        );

        assertEquals(1, firstPage.objects().size());
        assertTrue(firstPage.commonPrefixes().isEmpty());
        assertTrue(firstPage.truncated());
        assertNotEquals("images/nested/", firstPage.nextCursor());

        ListObjectsResult secondPage = ListObjectsPagination.paginate(
            List.of(objectMetadata),
            List.of("images/nested/"),
            new ListObjectsRequest("images/", 1, "/", firstPage.nextCursor(), false)
        );

        assertTrue(secondPage.objects().isEmpty());
        assertEquals(1, secondPage.commonPrefixes().size());
        assertEquals("images/nested/", secondPage.commonPrefixes().get(0));
        assertFalse(secondPage.truncated());
    }
}
