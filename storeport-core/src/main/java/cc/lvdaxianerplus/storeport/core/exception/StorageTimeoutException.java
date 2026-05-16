package cc.lvdaxianerplus.storeport.core.exception;

/**
 * 超时异常。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public final class StorageTimeoutException extends StorageException {

    /**
     * 创建异常。
     *
     * @param message 异常消息
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public StorageTimeoutException(String message) {
        super(message);
    }

    /**
     * 创建带原因的异常。
     *
     * @param message 异常消息
     * @param cause 原始原因
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public StorageTimeoutException(String message, Throwable cause) {
        super(message, cause);
    }
}
