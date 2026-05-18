package cc.lvdaxianerplus.storeport.router;

import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonBlank;
import static cc.lvdaxianerplus.storeport.core.internal.ModelValidation.requireNonNull;

/**
 * 批量 profile 校验的只读错误视图。
 *
 * @param errorType 异常类型名称
 * @param message 错误消息
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
public record BatchValidationError(
    String errorType,
    String message
) {

    /**
     * 创建只读错误视图。
     *
     * @param errorType 异常类型名称
     * @param message 错误消息
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public BatchValidationError {
        errorType = requireNonBlank(errorType, "errorType");
        message = requireNonNull(message, "message");
    }

    /**
     * 从运行时异常构建只读错误视图。
     *
     * @param error 原始异常
     * @return 只读错误视图
     * @author lvdaxianerplus
     * @date 2026-05-18
     */
    public static BatchValidationError from(RuntimeException error) {
        RuntimeException checkedError = requireNonNull(error, "error");
        String checkedMessage = checkedError.getMessage();

        if (checkedMessage == null) {
            checkedMessage = "";
        } else {
            // 保留原始消息内容，避免对调用方隐藏 provider 输出的失败语义。
        }

        return new BatchValidationError(checkedError.getClass().getSimpleName(), checkedMessage);
    }
}
