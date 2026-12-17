package org.example.biyeshejibackend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.example.biyeshejibackend.common.BizException;
import org.example.biyeshejibackend.dto.SpuAuditDTO;
import org.example.biyeshejibackend.entity.PmsSpu;
import org.example.biyeshejibackend.mapper.PmsSpuMapper;
import org.example.biyeshejibackend.service.PmsSpuService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * <p>
 * 商品SPU表 服务实现类
 * </p>
 *
 * @author digital-mall
 * @since 2026-11-16
 */
@Service
public class PmsSpuServiceImpl extends ServiceImpl<PmsSpuMapper, PmsSpu> implements PmsSpuService {

    @Override
    public boolean isPublic(Long spuId) {
        if (spuId == null) {
            return false;
        }
        return count(new LambdaQueryWrapper<PmsSpu>()
                .eq(PmsSpu::getId, spuId)
                .eq(PmsSpu::getAuditStatus, (byte) 1)
                .eq(PmsSpu::getStatus, (byte) 1)) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id, SpuAuditDTO dto) {
        if (id == null) {
            throw new BizException(400, "商品 id 不能为空");
        }
        if (dto == null || dto.getAuditStatus() == null) {
            throw new BizException(400, "审核状态不能为空");
        }
        int auditStatus = dto.getAuditStatus();
        if (auditStatus != 1 && auditStatus != 2) {
            throw new BizException(400, "状态只能是 1 通过 或 2 驳回");
        }
        // 驳回必须填原因（DTO 没 @NotBlank，否则通过时也会 400）
        if (auditStatus == 2 && (dto.getAuditReason() == null || dto.getAuditReason().isBlank())) {
            throw new BizException(400, "驳回必须填写原因");
        }

        PmsSpu existing = getById(id);
        if (existing == null) {
            throw new BizException(404, "商品不存在");
        }
        if (existing.getAuditStatus() == null || existing.getAuditStatus() != 0) {
            throw new BizException(400, "商品已审核或不存在");
        }

        int affected = baseMapper.update(null, new LambdaUpdateWrapper<PmsSpu>()
                .set(PmsSpu::getAuditStatus, (byte) auditStatus)
                .set(PmsSpu::getAuditReason, auditStatus == 2 ? dto.getAuditReason() : null)
                .set(PmsSpu::getStatus, (byte) (auditStatus == 1 ? 1 : 0))
                .eq(PmsSpu::getId, id)
                .eq(PmsSpu::getAuditStatus, (byte) 0));
        if (affected == 0) {
            throw new BizException(400, "商品已审核或不存在");
        }
    }
}
