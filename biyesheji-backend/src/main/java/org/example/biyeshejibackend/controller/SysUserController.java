package org.example.biyeshejibackend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.validation.Valid;
import org.example.biyeshejibackend.common.RequireRole;
import org.example.biyeshejibackend.common.Result;
import org.example.biyeshejibackend.dto.LoginVO;
import org.example.biyeshejibackend.dto.UserLoginDTO;
import org.example.biyeshejibackend.entity.SysUser;
import org.example.biyeshejibackend.service.SysUserService;
import org.example.biyeshejibackend.utils.UserContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 系统用户接口。
 * <p>
 * /sysUser/login 和 /sysUser/register 已在 WebMvcConfig 里排除拦截。
 */
@RestController
@RequestMapping("/sysUser")
public class SysUserController {

    private final SysUserService sysUserService;

    public SysUserController(SysUserService sysUserService) {
        this.sysUserService = sysUserService;
    }

    /** 登录：返回 token + userInfo + role */
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody UserLoginDTO dto) {
        return Result.success(sysUserService.login(dto));
    }

    /** 注册 */
    @PostMapping("/register")
    public Result<?> register(@Valid @RequestBody UserLoginDTO dto) {
        sysUserService.register(dto);
        return Result.success();
    }

    /** 当前登录用户（需要 token） */
    @GetMapping("/info")
    public Result<SysUser> info() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        SysUser user = sysUserService.getById(userId);
        if (user == null) {
            return Result.error(404, "用户不存在");
        }
        user.setPassword(null);
        return Result.success(user);
    }

    /** 用户分页（管理端）：仅管理员可查全部用户 */
    @RequireRole({"ADMIN"})
    @GetMapping("/page")
    public Result<IPage<SysUser>> page(@RequestParam(defaultValue = "1") long current,
                                       @RequestParam(defaultValue = "10") long size) {
        IPage<SysUser> page = sysUserService.page(new Page<>(current, size));
        page.getRecords().forEach(u -> u.setPassword(null));
        return Result.success(page);
    }
}
