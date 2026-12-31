package com.soundemotion.common.result;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/**
 * 全局统一 API 响应包装结构集合。
 *
 * <p>约定：成功响应使用 {@link DataEnvelope}（单个对象）或 {@link ListEnvelope}（列表 + meta 元信息）；
 * 错误响应统一使用 {@link ErrorEnvelope}（含业务错误码 code、中文提示 message、字段错误 details 和请求追踪 requestId）。</p>
 */
public final class ApiEnvelopes {

    private ApiEnvelopes() {
    }

    /**
     * 单对象成功响应包装。
     *
     * @param data 业务数据负载
     * @param <T>  数据类型
     */
    public record DataEnvelope<T>(T data) {
    }

    /**
     * 列表成功响应包装。
     *
     * @param data 当前页数据列表
     * @param meta 分页/总数等元数据
     * @param <T>  列表元素类型
     * @param <M>  元数据类型
     */
    public record ListEnvelope<T, M>(List<T> data, M meta) {
    }

    /**
     * 参数校验失败的单字段错误明细。
     *
     * @param field   出错字段名（如 email、content）
     * @param message 具体错误原因
     */
    public record FieldErrorDetail(String field, String message) {
    }

    /**
     * 错误详情体。
     *
     * @param code    业务错误码字符串（如 UNAUTHORIZED、VALIDATION_ERROR，供前端逻辑判断）
     * @param message 用户可读的错误提示
     * @param details 字段级错误列表（非字段校验错误时不输出该字段）
     */
    public record ErrorBody(
            String code,
            String message,
            @JsonInclude(JsonInclude.Include.NON_NULL) List<FieldErrorDetail> details
    ) {
        /**
         * 构造不带字段明细的错误体。
         *
         * @param code    错误码
         * @param message 错误提示
         * @return ErrorBody 实例
         */
        public static ErrorBody of(String code, String message) {
            return new ErrorBody(code, message, null);
        }
    }

    /**
     * 错误响应外层包装（与接口文档约定的 error 结构保持一致）。
     *
     * @param error     错误详情体
     * @param requestId 请求追踪 ID（与响应头 X-Request-Id 一致，方便排查日志）
     */
    public record ErrorEnvelope(ErrorBody error, String requestId) {
    }
}
