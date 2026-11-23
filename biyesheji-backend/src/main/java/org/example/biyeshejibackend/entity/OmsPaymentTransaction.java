package org.example.biyeshejibackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付流水表 oms_payment_transaction。
 * <p>
 * 记录每次支付请求与回调，用于对账。只有 create_time，没有 update_time / deleted，
 * 因此<b>不继承 BaseEntity</b>。
 */
@Getter
@Setter
@TableName("oms_payment_transaction")
public class OmsPaymentTransaction {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 订单号 */
    @TableField("order_no")
    private String orderNo;

    /** 外部支付流水号 */
    @TableField("transaction_id")
    private String transactionId;

    @TableField("pay_amount")
    private BigDecimal payAmount;

    /** 0失败 1成功 */
    @TableField("pay_status")
    private Integer payStatus;

    /** 回调报文 */
    @TableField("callback_content")
    private String callbackContent;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("create_time")
    private LocalDateTime createTime;
}
