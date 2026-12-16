package org.example.biyeshejibackend.common;

/**
 * 业务异常：用于在 Service 层抛出可预期的业务错误（如"账号或密码错误"），
 * 由 {@link GlobalExceptionHandler} 统一转成 {@code Result}。
 * <p>
 * 与程序异常（空指针、SQL 错）区分开：业务异常记 WARN、不带堆栈，
 * 且以 HTTP 200 + 业务 code 返回，前端靠 body.code 判断。
 */
public class BizException extends RuntimeException {

    private final int code;

    public BizException(int code, String msg) {
        super(msg);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
