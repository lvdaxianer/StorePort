package cc.lvdaxianerplus.storeport.http.spring;

import java.time.Instant;

/**
 * StorePort HTTP 错误响应模型。
 *
 * @param code 稳定错误码
 * @param message 面向调用方的错误说明
 * @param status HTTP 状态码
 * @param path 请求路径
 * @param timestamp 错误响应时间
 * @author lvdaxianerplus
 * @date 2026-05-18
 */
public record StorePortErrorResponse(
    String code,
    String message,
    int status,
    String path,
    Instant timestamp
) {
}
