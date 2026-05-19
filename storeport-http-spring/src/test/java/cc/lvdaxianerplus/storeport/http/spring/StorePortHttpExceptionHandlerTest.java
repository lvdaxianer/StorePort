package cc.lvdaxianerplus.storeport.http.spring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import cc.lvdaxianerplus.storeport.core.exception.StorageAccessDeniedException;
import cc.lvdaxianerplus.storeport.core.exception.StorageConflictException;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidConfigException;
import cc.lvdaxianerplus.storeport.core.exception.StorageNotFoundException;
import cc.lvdaxianerplus.storeport.core.exception.StorageOperationException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;

/**
 * StorePortHttpExceptionHandler 测试。
 *
 * @author lvdaxianerplus
 * @date 2026-05-19
 */
class StorePortHttpExceptionHandlerTest {

    private static final String REQUEST_PATH = "/objects/demo/list";

    /**
     * 验证字段错误缺少默认消息时仍返回稳定的 400 错误响应。
     *
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    @Test
    void shouldFallbackToGenericMessageWhenFieldErrorMessageMissing() {
        StorePortHttpExceptionHandler handler = new StorePortHttpExceptionHandler();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", REQUEST_PATH);
        BindException error = new BindException(new Object(), "query");

        error.addError(new FieldError("query", "limit", null, false, new String[] {"custom"}, null, null));

        ResponseEntity<StorePortErrorResponse> response = handler.handleBindingException(error, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("INVALID_REQUEST", response.getBody().code());
        assertEquals("request has invalid format", response.getBody().message());
        assertEquals(HttpStatus.BAD_REQUEST.value(), response.getBody().status());
        assertEquals(REQUEST_PATH, response.getBody().path());
        assertNotNull(response.getBody().timestamp());
    }

    /**
     * 验证缺失资源异常会映射为统一 404 错误响应。
     *
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    @Test
    void shouldMapStorageNotFoundExceptionToNotFoundResponse() {
        StorePortHttpExceptionHandler handler = new StorePortHttpExceptionHandler();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", REQUEST_PATH);

        ResponseEntity<StorePortErrorResponse> response = handler.handleNotFound(
            new StorageNotFoundException("object not found: images/logo.txt"),
            request
        );

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("NOT_FOUND", response.getBody().code());
        assertEquals("object not found: images/logo.txt", response.getBody().message());
        assertEquals(HttpStatus.NOT_FOUND.value(), response.getBody().status());
        assertEquals(REQUEST_PATH, response.getBody().path());
        assertNotNull(response.getBody().timestamp());
    }

    /**
     * 验证访问拒绝异常会映射为统一 403 错误响应。
     *
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    @Test
    void shouldMapStorageAccessDeniedExceptionToForbiddenResponse() {
        StorePortHttpExceptionHandler handler = new StorePortHttpExceptionHandler();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", REQUEST_PATH);

        ResponseEntity<StorePortErrorResponse> response = handler.handleAccessDenied(
            new StorageAccessDeniedException("access denied for object: images/logo.txt"),
            request
        );

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("ACCESS_DENIED", response.getBody().code());
        assertEquals("access denied for object: images/logo.txt", response.getBody().message());
        assertEquals(HttpStatus.FORBIDDEN.value(), response.getBody().status());
        assertEquals(REQUEST_PATH, response.getBody().path());
        assertNotNull(response.getBody().timestamp());
    }

    /**
     * 验证资源冲突异常会映射为统一 409 错误响应。
     *
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    @Test
    void shouldMapStorageConflictExceptionToConflictResponse() {
        StorePortHttpExceptionHandler handler = new StorePortHttpExceptionHandler();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", REQUEST_PATH);

        ResponseEntity<StorePortErrorResponse> response = handler.handleConflict(
            new StorageConflictException("object already exists: images/logo.txt"),
            request
        );

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("CONFLICT", response.getBody().code());
        assertEquals("object already exists: images/logo.txt", response.getBody().message());
        assertEquals(HttpStatus.CONFLICT.value(), response.getBody().status());
        assertEquals(REQUEST_PATH, response.getBody().path());
        assertNotNull(response.getBody().timestamp());
    }

    /**
     * 验证缺少异常消息时会退回稳定的 500 默认消息。
     *
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    @Test
    void shouldFallbackToGenericOperationMessageWhenExceptionMessageMissing() {
        StorePortHttpExceptionHandler handler = new StorePortHttpExceptionHandler();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", REQUEST_PATH);

        ResponseEntity<StorePortErrorResponse> response = handler.handleOperationFailure(
            new StorageOperationException(null),
            request
        );

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("OPERATION_FAILED", response.getBody().code());
        assertEquals("storage operation failed", response.getBody().message());
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR.value(), response.getBody().status());
        assertEquals(REQUEST_PATH, response.getBody().path());
        assertNotNull(response.getBody().timestamp());
    }

    /**
     * 验证配置异常会映射为统一 500 错误响应。
     *
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    @Test
    void shouldMapStorageInvalidConfigExceptionToInternalServerErrorResponse() {
        StorePortHttpExceptionHandler handler = new StorePortHttpExceptionHandler();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", REQUEST_PATH);

        ResponseEntity<StorePortErrorResponse> response = handler.handleInvalidConfig(
            new StorageInvalidConfigException("localfs profile has invalid rootDir"),
            request
        );

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("INVALID_CONFIG", response.getBody().code());
        assertEquals("localfs profile has invalid rootDir", response.getBody().message());
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR.value(), response.getBody().status());
        assertEquals(REQUEST_PATH, response.getBody().path());
        assertNotNull(response.getBody().timestamp());
    }
}
