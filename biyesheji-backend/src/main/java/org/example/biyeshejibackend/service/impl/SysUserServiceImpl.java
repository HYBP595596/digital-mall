package org.example.biyeshejibackend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.example.biyeshejibackend.common.BizException;
import org.example.biyeshejibackend.dto.LoginVO;
import org.example.biyeshejibackend.dto.UserLoginDTO;
import org.example.biyeshejibackend.entity.SysRole;
import org.example.biyeshejibackend.entity.SysUser;
import org.example.biyeshejibackend.entity.SysUserRole;
import org.example.biyeshejibackend.mapper.SysUserMapper;
import org.example.biyeshejibackend.service.SysRoleService;
import org.example.biyeshejibackend.service.SysUserRoleService;
import org.example.biyeshejibackend.service.SysUserService;
import org.example.biyeshejibackend.utils.JwtUtil;
import org.example.biyeshejibackend.utils.PasswordUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 用户表 服务实现类。
 * <p>
 * 登录/注册的业务逻辑（校验、抛 BizException）都收在这里，
 * Controller 只做参数接收与返回值包装。
 */
@Slf4j
@Service
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser>
        implements SysUserService {

    /** 查不到角色时使用的默认角色：普通买家 */
    private static final String DEFAULT_ROLE = "USER";

    private final SysUserRoleService userRoleService;
    private final SysRoleService roleService;

    public SysUserServiceImpl(SysUserRoleService userRoleService,
                              SysRoleService roleService) {
        this.userRoleService = userRoleService;
        this.roleService = roleService;
    }

    @Override
    public LoginVO login(UserLoginDTO dto) {
        SysUser user = getOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, dto.getUsername()));

        // 账号不存在 / 密码错误统一提示，防止枚举账号
        if (user == null || !PasswordUtil.matches(dto.getPassword(), user.getPassword())) {
            throw new BizException(400, "账号或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException(403, "账号已被禁用");
        }

        // 先算角色，再签发带 role claim 的 token（顺序不能反）
        String role = getRoleCode(user.getId());
        String token = JwtUtil.createToken(user.getId(), user.getUsername(), role);

        // 不返回密码哈希
        user.setPassword(null);

        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setUserInfo(user);
        vo.setRole(role);
        return vo;
    }

    /**
     * 注册：保存用户 + 绑定默认角色 USER（同一事务）。
     * <p>
     * 角色 id 按 role_code='USER' 查，不硬编码。
     * 唯一键 uk_user_role(user_id, role_id) 兜底，无需额外查重。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void register(UserLoginDTO dto) {
        long exists = count(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, dto.getUsername()));
        if (exists > 0) {
            throw new BizException(400, "账号已存在");
        }

        SysUser user = new SysUser();
        user.setUsername(dto.getUsername());
        user.setPassword(PasswordUtil.encode(dto.getPassword()));
        user.setStatus(1);
        save(user);

        // 按 role_code 查默认角色，不硬编码 role_id
        SysRole defaultRole = roleService.getOne(
                new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, DEFAULT_ROLE));
        if (defaultRole == null) {
            // 角色数据缺失时不阻断注册，登录时会由 getRoleCode 兜底成 USER
            log.warn("sys_role 缺少 role_code={} 的记录，跳过角色绑定", DEFAULT_ROLE);
            return;
        }
        SysUserRole ur = new SysUserRole();
        ur.setUserId(user.getId());
        ur.setRoleId(defaultRole.getId());
        userRoleService.save(ur);
    }

    /**
     * 查询用户角色编码。
     * <p>
     * 一个用户可能绑定多个角色，按 ADMIN &gt; MERCHANT &gt; USER 的优先级取值；
     * 没有绑定 / 角色被逻辑删除 / 编码为空时统一回落默认角色。
     */
    @Override
    public String getRoleCode(Long userId) {
        if (userId == null) {
            return DEFAULT_ROLE;
        }

        List<SysUserRole> urs = userRoleService.list(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        if (urs.isEmpty()) {
            return DEFAULT_ROLE;
        }

        List<Long> roleIds = urs.stream()
                .map(SysUserRole::getRoleId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (roleIds.isEmpty()) {
            return DEFAULT_ROLE;
        }

        // listByIds 会自动带 deleted=0，被逻辑删除的角色不参与
        Set<String> codes = roleService.listByIds(roleIds).stream()
                .map(SysRole::getRoleCode)
                .filter(c -> c != null && !c.isBlank())
                .collect(Collectors.toSet());

        if (codes.contains("ADMIN")) {
            return "ADMIN";
        }
        if (codes.contains("MERCHANT")) {
            return "MERCHANT";
        }
        return DEFAULT_ROLE;
    }
}
