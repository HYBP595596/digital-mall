package org.example.biyeshejibackend.dto;

import lombok.Data;

import java.util.List;

/**
 * 购物车按店铺分组。
 */
@Data
public class CartShopGroup {

    private Long shopId;

    private String shopName;

    /** 0关店 1正常；null = 店铺已被删 */
    private Byte shopStatus;

    private List<CartItemVO> items;
}
