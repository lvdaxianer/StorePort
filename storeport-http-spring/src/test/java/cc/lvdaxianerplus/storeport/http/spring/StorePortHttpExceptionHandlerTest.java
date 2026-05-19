package cc.lvdaxianerplus.storeport.http.spring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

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
}
