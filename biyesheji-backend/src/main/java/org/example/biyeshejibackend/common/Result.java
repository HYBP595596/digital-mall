package org.example.biyeshejibackend.common;

import lombok.Data;

/**
 * 统一接口返回结构。
 * <p>
 * 前端约定：{@code code === 200} 表示成功，其余为失败；
 * 失败时 {@code msg} 里是可以直接弹给用户看的中文提示。
 *
 * @param <T> 业务数据类型
 */
@Data
public class Result<T> {

    /** 200 成功；400 参数/业务错误；401 未登录；403 无权限；500 系统异常 */
    private Integer code;
    private String msg;
    private T data;

    public static <T> Result<T> success(T data) {
        Result<T> r = new Result<>();
        r.setCode(200);
        r.setMsg("操作成功");
        r.setData(data);
        return r;
    }

    public static Result<?> success() {
        return success(null);
    }

    public static <T> Result<T> error(Integer code, String msg) {
        Result<T> r = new Result<>();
        r.setCode(code);
        r.setMsg(msg);
        return r;
    }
}
