package com.aiplatform.common;

/**
 * 业务异常类
 * 用于在Service层抛出可预见的业务错误，由GlobalExceptionHandler统一捕获处理
 */
public class BusinessException extends RuntimeException {

    /** 业务错误码 */
    private final int code;

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public BusinessException(int code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    /** 快捷创建400错误 */
    public static BusinessException badRequest(String message) {
        return new BusinessException(400, message);
    }

    /** 快捷创建404错误 */
    public static BusinessException notFound(String message) {
        return new BusinessException(404, message);
    }

    /** 快捷创建403错误 */
    public static BusinessException forbidden(String message) {
        return new BusinessException(403, message);
    }

    /** 快捷创建401错误 */
    public static BusinessException unauthorized(String message) {
        return new BusinessException(401, message);
    }

    public int getCode() { return code; }
}
