package org.example.biyeshejibackend.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 购物车列表的一项：购物车行 + SKU/SPU 实时信息。
 */
@Data
public class CartItemVO {

    private Long cartId;

    private Long spuId;

    private Long shopId;

    private Long skuId;

    private String skuCode;

    private String skuName;

    private String skuImage;

    private String spuName;

    /** 实时 SKU 价（非加购快照） */
    private BigDecimal price;

    private Integer quantity;

    private Integer stock;

    /** price * quantity */
    private BigDecimal subtotal;

    /** false = SKU/SPU 已下架/删/售罄/数量超库存，前端应打「已失效」标并禁止下单 */
    private Boolean valid;
}
