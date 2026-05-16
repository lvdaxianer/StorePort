package cc.lvdaxianerplus.storeport.core.exception;

/**
 * StorePort 异常体系根类型。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public class StorageException extends RuntimeException {

    /**
     * 创建异常。
     *
     * @param message 异常消息
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public StorageException(String message) {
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
    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
