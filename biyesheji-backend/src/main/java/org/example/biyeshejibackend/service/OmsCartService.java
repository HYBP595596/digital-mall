package org.example.biyeshejibackend.service;

import org.example.biyeshejibackend.dto.CartAddDTO;
import org.example.biyeshejibackend.dto.CartAddResult;
import org.example.biyeshejibackend.dto.CartShopGroup;
import org.example.biyeshejibackend.entity.OmsCart;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * <p>
 * 购物车表 服务类
 * </p>
 *
 * @author digital-mall
 * @since 2026-11-16
 */
public interface OmsCartService extends IService<OmsCart> {

    /** 加购：同 user+sku 累加；超库存封顶并在结果里返回 adjusted */
    CartAddResult add(Long userId, CartAddDTO dto);

    /** 我的购物车（按店铺分组，实时组装 SKU/SPU/店铺信息） */
    List<CartShopGroup> list(Long userId);

    /** 改数量：校验归属 + 商品公开 + 库存 */
    void updateQuantity(Long userId, Long cartId, Integer quantity);

    /** 删单项（逻辑删除；校验归属） */
    void remove(Long userId, Long cartId);

    /** 清空我的购物车（逻辑删除；按 userId 过滤） */
    void clear(Long userId);
}
