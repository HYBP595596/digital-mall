package org.example.biyeshejibackend.service;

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
     * 供子资源接口（参数值、标签）校验父商品是否公开，id 为空或不存在返回 false。
     */
    boolean isPublic(Long spuId);
}
