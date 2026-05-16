package cc.lvdaxianerplus.storeport.core.exception;

/**
 * 对象不存在异常。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public final class StorageNotFoundException extends StorageException {

    /**
     * 创建异常。
     *
     * @param message 异常消息
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public StorageNotFoundException(String message) {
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
    public StorageNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
