package org.example.biyeshejibackend.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import org.example.biyeshejibackend.dto.ShopApplyDTO;
import org.example.biyeshejibackend.dto.ShopAuditDTO;
import org.example.biyeshejibackend.entity.UmsShopApply;

import java.util.List;

/**
 * <p>
 * 入驻申请表 服务类
 * </p>
 *
 * @author digital-mall
 * @since 2026-11-16
 */
public interface UmsShopApplyService extends IService<UmsShopApply> {

    /** 提交入驻申请（已有店铺 / 已有待审申请 → 400） */
    UmsShopApply apply(Long userId, ShopApplyDTO dto);

    /** 我的申请记录（按 id 倒序） */
    List<UmsShopApply> my(Long userId);

    /** 管理端申请分页（可选 status 过滤） */
    IPage<UmsShopApply> adminPage(long current, long size, Byte status);

    /** 审核：通过→建店 + 绑 MERCHANT 角色；驳回→写 remark（驳回必填） */
    void audit(Long applyId, ShopAuditDTO dto);
}
