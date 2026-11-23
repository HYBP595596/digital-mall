package org.example.biyeshejibackend.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.example.biyeshejibackend.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;

/**
 * <p>
 * 主订单表
 * </p>
 *
 * @author digital-mall
 * @since 2026-11-16
 */
@Getter
@Setter
@TableName("oms_order_main")
public class OmsOrderMain extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @TableField("order_no")
    private String orderNo;

    @TableField("user_id")
    private Long userId;

    @TableField("total_amount")
    private BigDecimal totalAmount;

    @TableField("freight_amount")
    private BigDecimal freightAmount;

    @TableField("discount_amount")
    private BigDecimal discountAmount;

    @TableField("pay_amount")
    private BigDecimal payAmount;

    @TableField("refund_amount")
    private BigDecimal refundAmount;

    /**
     * 0待付款 1待发货 2部分发货 3已发货 4已完成 5已取消
     */
    @TableField("status")
    private Byte status;

    /**
     * 0未支付 1已支付
     */
    @TableField("pay_status")
    private Byte payStatus;

    @TableField("pay_time")
    private LocalDateTime payTime;

    @TableField("close_time")
    private LocalDateTime closeTime;

    /**
     * 地址快照JSON
     */
    @TableField("address_snapshot")
    private String addressSnapshot;

    @TableField("remark")
    private String remark;

    @TableField("version")
    private Integer version;
}
