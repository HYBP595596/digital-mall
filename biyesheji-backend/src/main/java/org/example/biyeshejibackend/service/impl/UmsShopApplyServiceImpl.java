package org.example.biyeshejibackend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.example.biyeshejibackend.common.BizException;
import org.example.biyeshejibackend.dto.ShopApplyDTO;
import org.example.biyeshejibackend.dto.ShopAuditDTO;
import org.example.biyeshejibackend.entity.SysRole;
import org.example.biyeshejibackend.entity.SysUserRole;
import org.example.biyeshejibackend.entity.UmsShop;
import org.example.biyeshejibackend.entity.UmsShopApply;
import org.example.biyeshejibackend.mapper.UmsShopApplyMapper;
import org.example.biyeshejibackend.mapper.UmsShopMapper;
import org.example.biyeshejibackend.service.SysRoleService;
import org.example.biyeshejibackend.service.SysUserRoleService;
import org.example.biyeshejibackend.service.UmsShopApplyService;
import org.example.biyeshejibackend.service.UmsShopService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 入驻申请服务实现（提交申请 / 我的申请 / 管理端分页 / 审核）。
 * <p>
 * 审核通过事务：ums_shop_apply 条件更新 → 建 ums_shop（shop_logo 留空，status=1）→ 绑 MERCHANT 角色
 * （按 role_code 查，不硬编码 role_id；不删用户原有 USER 绑定，登录时按 ADMIN&gt;MERCHANT&gt;USER 优先级取值）。
 * 审核通过后该用户旧 JWT 仍带 USER role，需重新登录才生效。
 */
@Service
public class UmsShopApplyServiceImpl extends ServiceImpl<UmsShopApplyMapper, UmsShopApply>
        implements UmsShopApplyService {

    private final UmsShopService umsShopService;
    private final UmsShopMapper umsShopMapper;
    private final SysRoleService sysRoleService;
    private final SysUserRoleService sysUserRoleService;

    public UmsShopApplyServiceImpl(UmsShopService umsShopService,
                                   UmsShopMapper umsShopMapper,
                                   SysRoleService sysRoleService,
                                   SysUserRoleService sysUserRoleService) {
        this.umsShopService = umsShopService;
        this.umsShopMapper = umsShopMapper;
        this.sysRoleService = sysRoleService;
        this.sysUserRoleService = sysUserRoleService;
    }

    // ==================== apply ====================
    @Override
    public UmsShopApply apply(Long userId, ShopApplyDTO dto) {
        if (userId == null) {
            throw new BizException(401, "未登录");
        }
        if (dto == null) {
            throw new BizException(400, "参数不能为空");
        }
        // 已有店铺（包含逻辑删除的旧店：uk_user_id 全表唯一，逻辑删除的旧店仍占用）
        if (umsShopMapper.countByUserIdIncludeDeleted(userId) > 0) {
            throw new BizException(400, "已有店铺");
        }
        long pending = count(new LambdaQueryWrapper<UmsShopApply>()
                .eq(UmsShopApply::getUserId, userId)
                .eq(UmsShopApply::getStatus, (byte) 0));
        if (pending > 0) {
            throw new BizException(400, "已有待审核申请");
        }

        UmsShopApply apply = new UmsShopApply();
        apply.setUserId(userId);
        apply.setShopName(dto.getShopName().trim());
        apply.setIdCard(dto.getIdCard().trim());
        apply.setStatus((byte) 0);
        save(apply);
        return apply;
    }

    // ==================== my ====================
    @Override
    public List<UmsShopApply> my(Long userId) {
        if (userId == null) {
            throw new BizException(401, "未登录");
        }
        return list(new LambdaQueryWrapper<UmsShopApply>()
                .eq(UmsShopApply::getUserId, userId)
                .orderByDesc(UmsShopApply::getId));
    }

    // ==================== adminPage ====================
    @Override
    public IPage<UmsShopApply> adminPage(long current, long size, Byte status) {
        long cur = current <= 0 ? 1 : current;
        long sz = size <= 0 ? 10 : size;
        LambdaQueryWrapper<UmsShopApply> w = new LambdaQueryWrapper<>();
        if (status != null) {
            w.eq(UmsShopApply::getStatus, status);
        }
        w.orderByDesc(UmsShopApply::getId);
        return page(new Page<>(cur, sz), w);
    }

    // ==================== audit ====================
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long applyId, ShopAuditDTO dto) {
        if (applyId == null) {
            throw new BizException(400, "申请 id 不能为空");
        }
        if (dto == null || dto.getStatus() == null) {
            throw new BizException(400, "审核状态不能为空");
        }
        int status = dto.getStatus();
        if (status != 1 && status != 2) {
            throw new BizException(400, "状态只能是 1 通过 或 2 驳回");
        }

        UmsShopApply apply = getById(applyId);
        if (apply == null) {
            throw new BizException(404, "申请不存在");
        }
        if (apply.getStatus() == null || apply.getStatus() != 0) {
            throw new BizException(400, "已审核");
        }
        if (status == 2 && (dto.getRemark() == null || dto.getRemark().isBlank())) {
            throw new BizException(400, "驳回必须填写原因");
        }

        // 条件更新防重复审核
        int affected = baseMapper.update(null, new LambdaUpdateWrapper<UmsShopApply>()
                .set(UmsShopApply::getStatus, (byte) status)
                .set(UmsShopApply::getRemark, status == 2 ? dto.getRemark() : null)
                .eq(UmsShopApply::getId, applyId)
                .eq(UmsShopApply::getStatus, (byte) 0));
        if (affected == 0) {
            throw new BizException(400, "已审核");
        }
        if (status != 1) {
            return;   // 驳回：只更新状态
        }

        // ===== 通过：建店 + 绑 MERCHANT 角色（同一事务） =====
        if (umsShopMapper.countByUserIdIncludeDeleted(apply.getUserId()) > 0) {
            throw new BizException(400, "该用户已有店铺");
        }
        SysRole merchant = sysRoleService.getOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, "MERCHANT"), false);
        if (merchant == null) {
            throw new BizException(500, "系统缺少 MERCHANT 角色");
        }

        UmsShop shop = new UmsShop();
        shop.setUserId(apply.getUserId());
        shop.setShopName(apply.getShopName());
        shop.setShopLogo(null);
        shop.setStatus((byte) 1);
        try {
            umsShopService.save(shop);
        } catch (DuplicateKeyException e) {
            throw new BizException(400, "该用户已有店铺");   // 事务回滚
        }

        boolean exists = sysUserRoleService.count(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getUserId, apply.getUserId())
                .eq(SysUserRole::getRoleId, merchant.getId())) > 0;
        if (!exists) {
            try {
                SysUserRole ur = new SysUserRole();
                ur.setUserId(apply.getUserId());
                ur.setRoleId(merchant.getId());
                sysUserRoleService.save(ur);
            } catch (DuplicateKeyException e) {
                // 并发下另一事务已绑，忽略
            }
        }
    }
}
