package org.example.biyeshejibackend.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.validation.Valid;
import org.example.biyeshejibackend.common.Result;
import org.example.biyeshejibackend.dto.UserLoginDTO;
import org.example.biyeshejibackend.entity.SysUser;
import org.example.biyeshejibackend.service.SysUserService;
import org.example.biyeshejibackend.utils.JwtUtil;
import org.example.biyeshejibackend.utils.PasswordUtil;
import org.example.biyeshejibackend.utils.UserContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 用户接口：登录、注册、获取当前登录用户。
 * <p>
 * login / register 在 {@code WebMvcConfig} 里已配置为免登录访问；
 * {@code /sysUser/info} 需要携带 token。
 */
@RestController
@RequestMapping("/sysUser")
public class SysUserController {

    private final SysUserService userService;

    public SysUserController(SysUserService userService) {
        this.userService = userService;
    }

    /**
     * 登录：校验账号密码（BCrypt），成功后返回 JWT。
     */
    @PostMapping("/login")
    public Result<?> login(@RequestBody @Valid UserLoginDTO dto) {
        SysUser user = userService.getOne(
                new QueryWrapper<SysUser>().eq("username", dto.getUsername()));

        if (user == null || !PasswordUtil.matches(dto.getPassword(), user.getPassword())) {
            return Result.error(400, "账号或密码错误");
        }
        // status 是 Integer，可能为 null，不能直接与 0 比较（会 NPE）
        if (user.getStatus() != null && user.getStatus() == 0) {
            return Result.error(403, "账号已被禁用");
        }

        String token = JwtUtil.createToken(user.getId(), user.getUsername());

        // 不要把密码哈希返回给前端
        user.setPassword(null);

        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("userInfo", user);
        return Result.success(data);
    }

    /**
     * 注册：密码用 BCrypt 加密后入库。
     * <p>
     * 新增用户默认启用（status = 1）。
     */
    @PostMapping("/register")
    public Result<?> register(@RequestBody SysUser user) {
        if (user.getUsername() == null || user.getUsername().isBlank()
                || user.getPassword() == null || user.getPassword().isBlank()) {
            return Result.error(400, "账号和密码不能为空");
        }
        Long sameName = userService.count(
                new QueryWrapper<SysUser>().eq("username", user.getUsername()));
        if (sameName != null && sameName > 0) {
            return Result.error(400, "账号已存在");
        }

        user.setId(null);
        user.setPassword(PasswordUtil.encode(user.getPassword()));
        user.setStatus(1);
        userService.save(user);

        user.setPassword(null);
        return Result.success(user);
    }

    /**
     * 获取当前登录用户信息（前端首页用）。
     * <p>
     * userId 来自拦截器解析 JWT 后放进 {@link UserContext} 的值，
     * 所以只要 token 有效，这里一定拿得到。
     */
    @GetMapping("/info")
    public Result<?> info() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        SysUser user = userService.getById(userId);
        if (user == null) {
            return Result.error(404, "用户不存在");
        }
        // 不把密码哈希返回给前端
        user.setPassword(null);
        return Result.success(user);
    }
}
