package org.example.biyeshejibackend.common.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 操作日志注解，标在 Controller 的写接口上（读接口不标，避免日志量过大）。
 * <p>
 * 由 {@code OperLogInterceptor} 在请求完成后统一写入 sys_oper_log。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Log {

    /** 操作标题，如「商品审核」 */
    String title();

    /**
     * 业务类型（对应 sys_oper_log.business_type）：
     * 0=其它 1=新增 2=修改 3=删除 4=审核 7=支付
     */
    int businessType() default 0;
}
