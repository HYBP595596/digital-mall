package org.example.biyeshejibackend.dto;

import lombok.Data;
import org.example.biyeshejibackend.entity.OmsOrderItem;
import org.example.biyeshejibackend.entity.OmsRefundRecord;

import java.util.List;

/**
 * 订单详情里的一个子订单（按店铺拆分）+ 明细 + 最新退款记录。
 */
@Data
public class OrderSubVO {

    private Long subId;

    private String subOrderNo;

    private Long shopId;

    private String shopName;

    /** 0待发货 1已发货 2已收货 3退款中 4已退款 */
    private Byte status;

    private List<OmsOrderItem> items;

    /** 该子单最新一条退款记录（按 id 倒序取首条；无退款为 null） */
    private OmsRefundRecord refundRecord;
}
