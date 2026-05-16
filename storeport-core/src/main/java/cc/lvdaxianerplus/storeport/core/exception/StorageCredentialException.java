package cc.lvdaxianerplus.storeport.core.exception;

/**
 * 凭证解析异常。
 *
 * @author lvdaxianerplus
 * @date 2026-05-16
 */
public final class StorageCredentialException extends StorageException {

    /**
     * 创建异常。
     *
     * @param message 异常消息
     * @author lvdaxianerplus
     * @date 2026-05-16
     */
    public StorageCredentialException(String message) {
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
    public StorageCredentialException(String message, Throwable cause) {
        super(message, cause);
    }
}
