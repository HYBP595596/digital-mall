package org.example.biyeshejibackend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退款记录列表 VO：退款记录字段 + 列表展示补充（orderNo / shopName）。
 */
@Data
public class RefundRecordVO {

    private Long id;

    private String refundNo;

    private String subOrderNo;

    private BigDecimal refundAmount;

    private String reason;

    /** 0待商家审核 1商家同意 2商家拒绝 3待平台介入 4平台同意 5平台拒绝 6已关闭 */
    private Integer status;

    /** 申请前子单状态（1已发货 2已收货） */
    private Integer prevSubStatus;

    private String merchantReply;

    private String appealReason;

    private String adminReply;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    /** 所属主订单号（孤儿数据为 null） */
    private String orderNo;

    /** 所属店铺名（孤儿数据为 null） */
    private String shopName;
}
