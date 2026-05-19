package cc.lvdaxianerplus.storeport.http.spring;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonBlank;

import cc.lvdaxianerplus.storeport.core.exception.StorageAccessDeniedException;
import cc.lvdaxianerplus.storeport.core.exception.StorageConflictException;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidConfigException;
import cc.lvdaxianerplus.storeport.core.exception.StorageInvalidRequestException;
import cc.lvdaxianerplus.storeport.core.exception.StorageNotFoundException;
import cc.lvdaxianerplus.storeport.core.exception.StorageOperationException;
import cc.lvdaxianerplus.storeport.core.exception.StorageProfileNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.logging.Level;
import java.util.logging.Logger;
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

    private static final Logger LOGGER = Logger.getLogger(StorePortHttpExceptionHandler.class.getName());
    private static final String INVALID_REQUEST_CODE = "INVALID_REQUEST";
    private static final String INVALID_REQUEST_MESSAGE = "request has invalid format";
    private static final String NOT_FOUND_CODE = "NOT_FOUND";
    private static final String NOT_FOUND_MESSAGE = "resource not found";
    private static final String ACCESS_DENIED_CODE = "ACCESS_DENIED";
    private static final String ACCESS_DENIED_MESSAGE = "access denied";
    private static final String CONFLICT_CODE = "CONFLICT";
    private static final String CONFLICT_MESSAGE = "resource conflict";
    private static final String INVALID_CONFIG_CODE = "INVALID_CONFIG";
    private static final String INVALID_CONFIG_MESSAGE = "storage configuration is invalid";
    private static final String OPERATION_FAILED_CODE = "OPERATION_FAILED";
    private static final String OPERATION_FAILED_MESSAGE = "storage operation failed";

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
     * 处理资源不存在异常。
     *
     * @param error 资源不存在异常
     * @param request 当前请求
     * @return 统一 404 错误响应
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    @ExceptionHandler({StorageNotFoundException.class, StorageProfileNotFoundException.class})
    public ResponseEntity<StorePortErrorResponse> handleNotFound(
        RuntimeException error,
        HttpServletRequest request
    ) {
        return buildErrorResponse(HttpStatus.NOT_FOUND, NOT_FOUND_CODE, error.getMessage(), NOT_FOUND_MESSAGE, request, false, error);
    }

    /**
     * 处理访问拒绝异常。
     *
     * @param error 访问拒绝异常
     * @param request 当前请求
     * @return 统一 403 错误响应
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    @ExceptionHandler(StorageAccessDeniedException.class)
    public ResponseEntity<StorePortErrorResponse> handleAccessDenied(
        StorageAccessDeniedException error,
        HttpServletRequest request
    ) {
        return buildErrorResponse(
            HttpStatus.FORBIDDEN,
            ACCESS_DENIED_CODE,
            error.getMessage(),
            ACCESS_DENIED_MESSAGE,
            request,
            false,
            error
        );
    }

    /**
     * 处理资源冲突异常。
     *
     * @param error 资源冲突异常
     * @param request 当前请求
     * @return 统一 409 错误响应
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    @ExceptionHandler(StorageConflictException.class)
    public ResponseEntity<StorePortErrorResponse> handleConflict(
        StorageConflictException error,
        HttpServletRequest request
    ) {
        return buildErrorResponse(HttpStatus.CONFLICT, CONFLICT_CODE, error.getMessage(), CONFLICT_MESSAGE, request, false, error);
    }

    /**
     * 处理存储层非法请求异常。
     *
     * @param error 非法请求异常
     * @param request 当前请求
     * @return 统一 400 错误响应
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    @ExceptionHandler(StorageInvalidRequestException.class)
    public ResponseEntity<StorePortErrorResponse> handleStorageInvalidRequest(
        StorageInvalidRequestException error,
        HttpServletRequest request
    ) {
        return buildBadRequest(error.getMessage(), request);
    }

    /**
     * 处理存储配置异常。
     *
     * @param error 存储配置异常
     * @param request 当前请求
     * @return 统一 500 错误响应
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    @ExceptionHandler(StorageInvalidConfigException.class)
    public ResponseEntity<StorePortErrorResponse> handleInvalidConfig(
        StorageInvalidConfigException error,
        HttpServletRequest request
    ) {
        return buildErrorResponse(
            HttpStatus.INTERNAL_SERVER_ERROR,
            INVALID_CONFIG_CODE,
            error.getMessage(),
            INVALID_CONFIG_MESSAGE,
            request,
            true,
            error
        );
    }

    /**
     * 处理存储操作失败异常。
     *
     * @param error 存储操作失败异常
     * @param request 当前请求
     * @return 统一 500 错误响应
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    @ExceptionHandler({StorageOperationException.class, IllegalStateException.class})
    public ResponseEntity<StorePortErrorResponse> handleOperationFailure(
        RuntimeException error,
        HttpServletRequest request
    ) {
        return buildErrorResponse(
            HttpStatus.INTERNAL_SERVER_ERROR,
            OPERATION_FAILED_CODE,
            error.getMessage(),
            OPERATION_FAILED_MESSAGE,
            request,
            true,
            error
        );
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
        return buildErrorResponse(HttpStatus.BAD_REQUEST, INVALID_REQUEST_CODE, message, INVALID_REQUEST_MESSAGE, request, false, null);
    }

    /**
     * 构造统一错误响应。
     *
     * @param status HTTP 状态码
     * @param code 稳定错误码
     * @param message 错误说明
     * @param fallbackMessage 兜底错误说明
     * @param request 当前请求
     * @param shouldLog 是否记录日志
     * @param error 原始异常
     * @return 统一错误响应
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    private ResponseEntity<StorePortErrorResponse> buildErrorResponse(
        HttpStatus status,
        String code,
        String message,
        String fallbackMessage,
        HttpServletRequest request,
        boolean shouldLog,
        RuntimeException error
    ) {
        String resolvedPath = requirePath(request);
        String resolvedMessage = resolveMessage(message, fallbackMessage);

        if (shouldLog && error != null) {
            LOGGER.log(
                Level.SEVERE,
                "StorePort HTTP request failed, status=" + status.value() + ", path=" + resolvedPath + ", message=" + resolvedMessage,
                error
            );
        } else {
            // 预期业务异常与参数异常不额外记录错误日志，避免噪音。
        }

        return ResponseEntity.status(status)
            .body(new StorePortErrorResponse(
                code,
                resolvedMessage,
                status.value(),
                resolvedPath,
                Instant.now()
            ));
    }

    /**
     * 将异常消息转换为可稳定返回给调用方的说明。
     *
     * @param message 原始错误说明
     * @param fallbackMessage 兜底错误说明
     * @return 非空白错误说明
     * @author lvdaxianerplus
     * @date 2026-05-19
     */
    private String resolveMessage(String message, String fallbackMessage) {
        if (message == null || message.isBlank()) {
            return requireMessage(fallbackMessage);
        } else {
            return requireMessage(message);
        }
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
