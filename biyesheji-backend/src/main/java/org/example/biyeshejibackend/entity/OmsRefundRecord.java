package org.example.biyeshejibackend.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import org.example.biyeshejibackend.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;

/**
 * <p>
 * 退款记录表
 * </p>
 *
 * @author digital-mall
 * @since 2026-11-16
 */
@Getter
@Setter
@TableName("oms_refund_record")
public class OmsRefundRecord extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @TableField("sub_order_no")
    private String subOrderNo;

    @TableField("refund_no")
    private String refundNo;

    @TableField("refund_amount")
    private BigDecimal refundAmount;

    @TableField("reason")
    private String reason;

    /**
     * 0待审 1同意 2拒绝
     */
    @TableField("status")
    private Byte status;
}
