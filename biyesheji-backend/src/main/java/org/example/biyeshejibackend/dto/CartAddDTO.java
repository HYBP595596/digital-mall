package org.example.biyeshejibackend.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 加购请求体：{ skuId, quantity }。
 */
@Data
public class CartAddDTO {

    @NotNull(message = "skuId 不能为空")
    private Long skuId;

    /** 默认 1，<= 0 拒绝 */
    @Min(value = 1, message = "数量必须大于 0")
    private Integer quantity = 1;
}
