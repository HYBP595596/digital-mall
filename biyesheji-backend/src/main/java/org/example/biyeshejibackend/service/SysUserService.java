package org.example.biyeshejibackend.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.example.biyeshejibackend.dto.LoginVO;
import org.example.biyeshejibackend.dto.UserLoginDTO;
import org.example.biyeshejibackend.entity.SysUser;

/**
 * 用户表 服务类。
 */
public interface SysUserService extends IService<SysUser> {

    /**
     * 登录：校验账号密码，返回 token + 用户信息 + 角色。
     *
     * @throws org.example.biyeshejibackend.common.BizException 账号不存在 / 密码错 / 已禁用
     */
    LoginVO login(UserLoginDTO dto);

    /**
     * 注册：密码 BCrypt 加密后入库，默认启用。
     *
     * @throws org.example.biyeshejibackend.common.BizException 账号已存在
     */
    void register(UserLoginDTO dto);

    /**
     * 查询用户的角色编码（ADMIN / MERCHANT / USER），查不到返回 USER。
     */
    String getRoleCode(Long userId);
}
