package org.example.biyeshejibackend.dto;

import lombok.Data;
import org.example.biyeshejibackend.entity.OmsOrderItem;

import java.util.List;

/**
 * 订单详情里的一个子订单（按店铺拆分）+ 明细。
 */
@Data
public class OrderSubVO {

    private Long subId;

    private String subOrderNo;

    private Long shopId;

    private String shopName;

    /** 0待发货 1已发货 2已收货 3退款中 */
    private Byte status;

    private List<OmsOrderItem> items;
}
