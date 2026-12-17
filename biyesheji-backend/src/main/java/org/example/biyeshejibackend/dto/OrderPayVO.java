package org.example.biyeshejibackend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 模拟支付结果。
 */
@Data
public class OrderPayVO {

    private String orderNo;

    /** 主订单状态：支付成功后为 1（待发货） */
    private Integer status;

    /** 支付状态：1 已支付 */
    private Integer payStatus;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime payTime;
}
