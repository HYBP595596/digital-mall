package org.example.biyeshejibackend.dto;

import lombok.Data;
import org.example.biyeshejibackend.entity.SysUser;

/**
 * 登录响应。
 * <p>
 * 字段说明：
 * <ul>
 *   <li>{@code token} —— JWT，前端存 localStorage，后续请求放 Authorization 头；</li>
 *   <li>{@code userInfo} —— 用户信息（密码已置空）。前端 Login.vue 读的是这个字段名；</li>
 *   <li>{@code role} —— 角色编码 ADMIN / MERCHANT / USER，前端据此分流到后台或商城。</li>
 * </ul>
 */
@Data
public class LoginVO {

    private String token;

    private SysUser userInfo;

    /** ADMIN / MERCHANT / USER */
    private String role;
}
