package org.example.biyeshejibackend.service;

import org.example.biyeshejibackend.dto.SpuAuditDTO;
import org.example.biyeshejibackend.dto.SpuPublishDTO;
import org.example.biyeshejibackend.entity.PmsSpu;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 商品SPU表 服务类
 * </p>
 *
 * @author digital-mall
 * @since 2026-11-16
 */
public interface PmsSpuService extends IService<PmsSpu> {

    /**
     * 商品是否对公众可见：已审核通过（audit_status=1）且已上架（status=1）。
     * <p>
     * 供子资源接口（参数值、标签、SKU）校验父商品是否公开，id 为空或不存在返回 false。
     */
    boolean isPublic(Long spuId);

    /**
     * 商品审核：只允许审核待审商品（条件更新 WHERE audit_status=0）。
     * 通过(1) → audit_status=1 且 status=1（上架）；驳回(2) → audit_status=2、status=0，原因写 audit_reason（必填）。
     */
    void audit(Long id, SpuAuditDTO dto);

    /**
     * 发布商品（商家 / 管理员）：事务内创建 SPU + SKU + 参数值 + 标签（syncSpuTags）。
     * 强制待审、下架、销量归零；价格区间由 SKU 价格派生。
     */
    PmsSpu publish(Long userId, String role, SpuPublishDTO dto);
}
