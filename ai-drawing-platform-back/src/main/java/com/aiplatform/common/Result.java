package com.aiplatform.common;

/**
 * 统一API响应结果封装
 * 保持与原有Express后端完全一致的JSON格式: { "code": 200, "message": "...", "data": {...} }
 *
 * @param <T> data字段的数据类型
 */
public class Result<T> {

    /** 状态码，200表示成功，其他表示异常 */
    private int code;

    /** 提示信息 */
    private String message;

    /** 响应数据，可为null */
    private T data;

    private Result() {}

    private Result(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    // ===== 静态工厂方法 =====

    /** 成功响应（无数据） */
    public static <T> Result<T> ok() {
        return new Result<>(200, "success", null);
    }

    /** 成功响应（仅带消息，无数据） */
    public static Result<Void> ok(String message) {
        return new Result<>(200, message, null);
    }

    /** 成功响应（带数据） */
    public static <T> Result<T> ok(T data) {
        return new Result<>(200, "success", data);
    }

    /** 成功响应（带自定义消息和数据） */
    public static <T> Result<T> ok(String message, T data) {
        return new Result<>(200, message, data);
    }

    /** 失败响应 */
    public static <T> Result<T> error(int code, String message) {
        return new Result<>(code, message, null);
    }

    /** 400 Bad Request */
    public static <T> Result<T> badRequest(String message) {
        return new Result<>(400, message, null);
    }

    /** 401 Unauthorized */
    public static <T> Result<T> unauthorized(String message) {
        return new Result<>(401, message, null);
    }

    /** 403 Forbidden */
    public static <T> Result<T> forbidden(String message) {
        return new Result<>(403, message, null);
    }

    /** 404 Not Found */
    public static <T> Result<T> notFound(String message) {
        return new Result<>(404, message, null);
    }

    /** 429 Too Many Requests */
    public static <T> Result<T> tooManyRequests(String message) {
        return new Result<>(429, message, null);
    }

    /** 500 Internal Server Error */
    public static <T> Result<T> serverError(String message) {
        return new Result<>(500, message, null);
    }

    // ===== Getters / Setters =====

    public int getCode() { return code; }
    public void setCode(int code) { this.code = code; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public T getData() { return data; }
    public void setData(T data) { this.data = data; }
}
