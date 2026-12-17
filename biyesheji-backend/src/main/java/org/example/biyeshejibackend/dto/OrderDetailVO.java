package org.example.biyeshejibackend.dto;

import lombok.Data;
import org.example.biyeshejibackend.entity.OmsOrderMain;

import java.util.List;

/**
 * 订单详情：主订单 + 子订单列表（每个子单含明细）。
 */
@Data
public class OrderDetailVO {

    private OmsOrderMain main;

    private List<OrderSubVO> subs;
}
