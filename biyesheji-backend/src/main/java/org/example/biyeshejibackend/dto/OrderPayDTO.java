package org.example.biyeshejibackend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 模拟支付请求体：{ orderNo, payMethod }。
 */
@Data
public class OrderPayDTO {

    @NotBlank(message = "orderNo 不能为空")
    private String orderNo;

    /** 支付方式，当前只支持 SIMULATED（默认）；其他值返回 400 且不落流水 */
    private String payMethod = "SIMULATED";
}
