package org.example.biyeshejibackend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 提交订单请求体：整车下单（当前用户购物车全部项）+ 收货地址。
 */
@Data
public class OrderSubmitDTO {

    @NotNull(message = "请选择收货地址")
    private Long addressId;

    @Size(max = 255, message = "备注最多 255 字")
    private String remark;
}
