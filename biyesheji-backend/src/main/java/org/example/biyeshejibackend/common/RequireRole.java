package org.example.biyeshejibackend.common;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 角色权限注解，标注在 Controller 类或方法上。
 * <p>
 * 语义约定：
 * <ul>
 *   <li><b>匹配是「或」</b>：{@code @RequireRole({"ADMIN","MERCHANT"})} 表示二者之一即可；</li>
 *   <li><b>方法级优先于类级</b>：方法上有注解就用方法的，不再叠加类上的；</li>
 *   <li><b>没有注解 = 只需登录</b>：任意已登录用户可访问（保持既有接口的默认行为）。</li>
 * </ul>
 * 新增 Controller 接口时，写操作必须显式加此注解，否则默认只需登录即可访问。
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequireRole {

    /** 允许的角色编码：ADMIN / MERCHANT / USER */
    String[] value();
}
