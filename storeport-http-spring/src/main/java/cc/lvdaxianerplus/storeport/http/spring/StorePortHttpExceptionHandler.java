package cc.lvdaxianerplus.storeport.http.spring;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonBlank;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * StorePort HTTP 只读适配层异常映射。
 *
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
@RestControllerAdvice
public final class StorePortHttpExceptionHandler {

    private static final String INVALID_REQUEST_CODE = "INVALID_REQUEST";
    private static final String INVALID_REQUEST_MESSAGE = "request has invalid format";

    /**
     * 处理参数校验失败。
     *
     * @param error 参数校验异常
     * @return 统一 400 错误响应
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<StorePortErrorResponse> handleIllegalArgument(
        IllegalArgumentException error,
        HttpServletRequest request
    ) {
        return buildBadRequest(error.getMessage(), request);
    }

    /**
     * 处理缺少请求参数。
     *
     * @param error 缺少参数异常
     * @return 统一 400 错误响应
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<StorePortErrorResponse> handleMissingRequestParameter(
        MissingServletRequestParameterException error,
        HttpServletRequest request
    ) {
        return buildBadRequest(error.getParameterName() + " must not be null", request);
    }

    /**
     * 处理参数类型不匹配。
     *
     * @param error 参数类型转换异常
     * @return 统一 400 错误响应
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<StorePortErrorResponse> handleArgumentTypeMismatch(
        MethodArgumentTypeMismatchException error,
        HttpServletRequest request
    ) {
        return buildBadRequest(error.getName() + " has invalid format", request);
    }

    /**
     * 处理模型绑定校验失败。
     *
     * @param error 模型绑定异常
     * @param request 当前请求
     * @return 统一 400 错误响应
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    @ExceptionHandler({BindException.class, MethodArgumentNotValidException.class})
    public ResponseEntity<StorePortErrorResponse> handleBindingException(
        Exception error,
        HttpServletRequest request
    ) {
        return buildBadRequest(resolveBindingErrorMessage(error), request);
    }

    /**
     * 构造统一 400 错误响应。
     *
     * @param message 错误说明
     * @param request 当前请求
     * @return 400 错误响应
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private ResponseEntity<StorePortErrorResponse> buildBadRequest(String message, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(new StorePortErrorResponse(
                INVALID_REQUEST_CODE,
                requireMessage(message),
                HttpStatus.BAD_REQUEST.value(),
                requirePath(request),
                Instant.now()
            ));
    }

    /**
     * 校验错误消息不能为空白。
     *
     * @param message 错误说明
     * @return 已校验错误说明
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private String requireMessage(String message) {
        return requireNonBlank(message, "message");
    }

    /**
     * 校验请求路径不能为空白。
     *
     * @param request 当前请求
     * @return 已校验请求路径
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private String requirePath(HttpServletRequest request) {
        return requireNonBlank(request.getRequestURI(), "path");
    }

    /**
     * 提取模型绑定异常中的首个可读错误消息。
     *
     * @param error 绑定异常
     * @return 面向调用方的错误消息
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private String resolveBindingErrorMessage(Exception error) {
        if (error instanceof BindException bindException) {
            return resolveFieldErrorMessage(bindException.getFieldError());
        } else if (error instanceof MethodArgumentNotValidException methodArgumentNotValidException) {
            return resolveFieldErrorMessage(methodArgumentNotValidException.getBindingResult().getFieldError());
        } else {
            return INVALID_REQUEST_MESSAGE;
        }
    }

    /**
     * 将字段绑定错误转换为稳定消息。
     *
     * @param fieldError 字段错误
     * @return 面向调用方的错误消息
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    private String resolveFieldErrorMessage(FieldError fieldError) {
        if (fieldError == null) {
            return INVALID_REQUEST_MESSAGE;
        } else if ("typeMismatch".equals(fieldError.getCode())) {
            return fieldError.getField() + " has invalid format";
        } else if (fieldError.getDefaultMessage() == null || fieldError.getDefaultMessage().isBlank()) {
            return INVALID_REQUEST_MESSAGE;
        } else {
            return requireMessage(fieldError.getDefaultMessage());
        }
    }
}
