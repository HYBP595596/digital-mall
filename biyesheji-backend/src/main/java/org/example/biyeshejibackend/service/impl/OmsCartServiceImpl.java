package org.example.biyeshejibackend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.example.biyeshejibackend.common.BizException;
import org.example.biyeshejibackend.dto.CartAddDTO;
import org.example.biyeshejibackend.dto.CartAddResult;
import org.example.biyeshejibackend.dto.CartItemVO;
import org.example.biyeshejibackend.dto.CartShopGroup;
import org.example.biyeshejibackend.entity.OmsCart;
import org.example.biyeshejibackend.entity.PmsSku;
import org.example.biyeshejibackend.entity.PmsSpu;
import org.example.biyeshejibackend.entity.UmsShop;
import org.example.biyeshejibackend.mapper.OmsCartMapper;
import org.example.biyeshejibackend.service.OmsCartService;
import org.example.biyeshejibackend.service.PmsSkuService;
import org.example.biyeshejibackend.service.PmsSpuService;
import org.example.biyeshejibackend.service.UmsShopService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 购物车服务实现。
 * <p>
 * 约定：userId 一律由 Controller 从 JWT（UserContext）取，不信任前端；
 * 所有按 cartId 的操作都校验 cart.userId == 当前用户（水平越权）。
 */
@Service
public class OmsCartServiceImpl extends ServiceImpl<OmsCartMapper, OmsCart>
        implements OmsCartService {

    private final PmsSkuService pmsSkuService;
    private final PmsSpuService pmsSpuService;
    private final UmsShopService umsShopService;

    public OmsCartServiceImpl(PmsSkuService pmsSkuService,
                              PmsSpuService pmsSpuService,
                              UmsShopService umsShopService) {
        this.pmsSkuService = pmsSkuService;
        this.pmsSpuService = pmsSpuService;
        this.umsShopService = umsShopService;
    }

    // ==================== add ====================
    @Override
    @Transactional(rollbackFor = Exception.class)
    public CartAddResult add(Long userId, CartAddDTO dto) {
        if (userId == null) {
            throw new BizException(401, "未登录");
        }
        if (dto.getSkuId() == null) {
            throw new BizException(400, "skuId 不能为空");
        }
        int reqQty = dto.getQuantity() == null ? 1 : dto.getQuantity();
        if (reqQty <= 0) {
            throw new BizException(400, "数量必须大于 0");
        }

        PmsSku sku = pmsSkuService.getById(dto.getSkuId());
        if (sku == null) {
            throw new BizException(400, "商品不存在");
        }
        if (sku.getStock() == null || sku.getStock() <= 0) {
            throw new BizException(400, "已售罄");
        }
        // 父 SPU 必须是已审核上架
        if (!pmsSpuService.isPublic(sku.getSpuId())) {
            throw new BizException(400, "商品已下架");
        }

        // 同 user+sku 查重（@TableLogic 自动过滤已逻辑删除的旧行）
        OmsCart existing = getOne(new LambdaQueryWrapper<OmsCart>()
                .eq(OmsCart::getUserId, userId)
                .eq(OmsCart::getSkuId, sku.getId())
                .last("LIMIT 1"));

        int finalQty;
        boolean adjusted;
        if (existing != null) {
            int oldQty = existing.getQuantity() == null ? 0 : existing.getQuantity();
            int sum = oldQty + reqQty;
            if (sum > sku.getStock()) {
                finalQty = sku.getStock();
                adjusted = finalQty != oldQty;
            } else {
                finalQty = sum;
                adjusted = false;
            }
            existing.setQuantity(finalQty);
            updateById(existing);
            return buildAddResult(existing.getId(), finalQty, adjusted);
        }

        if (reqQty > sku.getStock()) {
            finalQty = sku.getStock();
            adjusted = true;
        } else {
            finalQty = reqQty;
            adjusted = false;
        }
        OmsCart cart = new OmsCart();
        cart.setUserId(userId);
        cart.setShopId(sku.getShopId());
        cart.setSpuId(sku.getSpuId());
        cart.setSkuId(sku.getId());
        cart.setQuantity(finalQty);
        save(cart);
        return buildAddResult(cart.getId(), finalQty, adjusted);
    }

    private CartAddResult buildAddResult(Long cartId, int qty, boolean adjusted) {
        CartAddResult r = new CartAddResult();
        r.setCartId(cartId);
        r.setQuantity(qty);
        r.setAdjusted(adjusted);
        if (adjusted) {
            r.setMessage("库存不足，已调整为 " + qty + " 件");
        }
        return r;
    }

    // ==================== list ====================
    @Override
    public List<CartShopGroup> list(Long userId) {
        if (userId == null) {
            throw new BizException(401, "未登录");
        }
        List<OmsCart> carts = list(new LambdaQueryWrapper<OmsCart>()
                .eq(OmsCart::getUserId, userId)
                .orderByDesc(OmsCart::getId));
        if (carts.isEmpty()) {
            return List.of();
        }

        // 批量查 3 张表，避免 N+1
        Set<Long> skuIds = carts.stream().map(OmsCart::getSkuId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> spuIds = carts.stream().map(OmsCart::getSpuId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> shopIds = carts.stream().map(OmsCart::getShopId)
                .filter(Objects::nonNull).collect(Collectors.toSet());

        Map<Long, PmsSku> skuMap = skuIds.isEmpty() ? Map.of()
                : pmsSkuService.listByIds(skuIds).stream()
                        .collect(Collectors.toMap(PmsSku::getId, s -> s));
        Map<Long, PmsSpu> spuMap = spuIds.isEmpty() ? Map.of()
                : pmsSpuService.listByIds(spuIds).stream()
                        .collect(Collectors.toMap(PmsSpu::getId, s -> s));
        Map<Long, UmsShop> shopMap = shopIds.isEmpty() ? Map.of()
                : umsShopService.listByIds(shopIds).stream()
                        .collect(Collectors.toMap(UmsShop::getId, s -> s));

        List<CartItemVO> items = new ArrayList<>();
        for (OmsCart c : carts) {
            items.add(toVO(c, skuMap.get(c.getSkuId()), spuMap.get(c.getSpuId())));
        }

        // 按 shopId 分组（LinkedHashMap 保持原顺序）
        Map<Long, List<CartItemVO>> grouped = items.stream()
                .collect(Collectors.groupingBy(CartItemVO::getShopId,
                        LinkedHashMap::new, Collectors.toList()));

        List<CartShopGroup> groups = new ArrayList<>();
        for (Map.Entry<Long, List<CartItemVO>> e : grouped.entrySet()) {
            CartShopGroup g = new CartShopGroup();
            g.setShopId(e.getKey());
            UmsShop shop = shopMap.get(e.getKey());
            g.setShopName(shop != null ? shop.getShopName() : "店铺#" + e.getKey());
            g.setShopStatus(shop != null ? shop.getStatus() : null);
            g.setItems(e.getValue());
            groups.add(g);
        }
        return groups;
    }

    private CartItemVO toVO(OmsCart c, PmsSku sku, PmsSpu spu) {
        CartItemVO vo = new CartItemVO();
        vo.setCartId(c.getId());
        vo.setShopId(c.getShopId());
        vo.setSpuId(c.getSpuId());
        vo.setSkuId(c.getSkuId());
        vo.setQuantity(c.getQuantity());

        boolean spuPublic = spu != null
                && spu.getAuditStatus() != null && spu.getAuditStatus() == 1
                && spu.getStatus() != null && spu.getStatus() == 1;

        // 名称只要 spu 存在就设，不看公开状态（下架商品也要能显示名字）
        if (spu != null) {
            vo.setSpuName(spu.getName());
        }

        if (sku != null) {
            vo.setSkuCode(sku.getSkuCode());
            vo.setSkuName(sku.getSkuName());
            vo.setSkuImage(sku.getImage());
            vo.setPrice(sku.getPrice());
            vo.setStock(sku.getStock());
            vo.setSubtotal(sku.getPrice() == null ? null
                    : sku.getPrice().multiply(BigDecimal.valueOf(c.getQuantity())));
        }

        // valid 要求：SPU 公开 + SKU 有库存 + 数量不超库存
        boolean stockOk = sku != null && sku.getStock() != null && sku.getStock() > 0
                && c.getQuantity() != null && c.getQuantity() <= sku.getStock();
        vo.setValid(spuPublic && stockOk);
        return vo;
    }

    // ==================== updateQuantity ====================
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateQuantity(Long userId, Long cartId, Integer quantity) {
        if (userId == null) {
            throw new BizException(401, "未登录");
        }
        if (quantity == null || quantity <= 0) {
            throw new BizException(400, "数量必须大于 0");
        }

        OmsCart cart = getById(cartId);
        // 非本人 / 不存在 统一报错，防探测别人 id
        if (cart == null || !Objects.equals(cart.getUserId(), userId)) {
            throw new BizException(404, "购物车项不存在");
        }
        PmsSku sku = pmsSkuService.getById(cart.getSkuId());
        if (sku == null) {
            throw new BizException(400, "商品已下架");
        }
        // 父 SPU 必须是公开状态
        if (!pmsSpuService.isPublic(sku.getSpuId())) {
            throw new BizException(400, "商品已下架");
        }
        if (sku.getStock() == null || quantity > sku.getStock()) {
            throw new BizException(400, "库存不足，当前库存 "
                    + (sku.getStock() == null ? 0 : sku.getStock()));
        }
        cart.setQuantity(quantity);
        updateById(cart);
    }

    // ==================== remove ====================
    @Override
    public void remove(Long userId, Long cartId) {
        if (userId == null) {
            throw new BizException(401, "未登录");
        }
        OmsCart cart = getById(cartId);
        if (cart == null || !Objects.equals(cart.getUserId(), userId)) {
            throw new BizException(404, "购物车项不存在");
        }
        removeById(cartId);   // @TableLogic → 逻辑删除
    }

    // ==================== clear ====================
    @Override
    public void clear(Long userId) {
        if (userId == null) {
            throw new BizException(401, "未登录");
        }
        remove(new LambdaQueryWrapper<OmsCart>().eq(OmsCart::getUserId, userId));
    }
}
