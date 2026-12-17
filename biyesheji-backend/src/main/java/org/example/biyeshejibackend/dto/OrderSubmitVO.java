package org.example.biyeshejibackend.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 提交订单结果。
 */
@Data
public class OrderSubmitVO {

    private Long mainId;

    private String orderNo;

    private BigDecimal payAmount;
}
