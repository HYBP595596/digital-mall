package org.example.biyeshejibackend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.example.biyeshejibackend.entity.PmsSpu;
import org.example.biyeshejibackend.mapper.PmsSpuMapper;
import org.example.biyeshejibackend.service.PmsSpuService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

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
}
