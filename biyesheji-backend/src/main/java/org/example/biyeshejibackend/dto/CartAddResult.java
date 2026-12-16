package org.example.biyeshejibackend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 加购结果：封顶后实际数量 + 是否被库存下调。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CartAddResult {

    private Long cartId;

    /** 实际入购物车的数量（封顶后） */
    private Integer quantity;

    /** true = 因为超库存被下调，前端应 toast「库存不足，已调整为 N 件」 */
    private Boolean adjusted;

    private String message;
}
