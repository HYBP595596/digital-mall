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
 * 退款记录表（P1-8 多方协商：买家申请 → 商家审核 → 拒绝后买家可申诉 → 平台裁决）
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
     * 0待商家审核 1商家同意 2商家拒绝 3待平台介入 4平台同意 5平台拒绝 6已关闭
     */
    @TableField("status")
    private Byte status;

    /**
     * 申请前子单状态（拒绝/撤销时回退用，1已发货 2已收货）
     */
    @TableField("prev_sub_status")
    private Byte prevSubStatus;

    /**
     * 商家审核回复（拒绝时必填）
     */
    @TableField("merchant_reply")
    private String merchantReply;

    /**
     * 买家申诉理由（申诉时必填）
     */
    @TableField("appeal_reason")
    private String appealReason;

    /**
     * 管理员裁决回复（拒绝时必填）
     */
    @TableField("admin_reply")
    private String adminReply;
}
