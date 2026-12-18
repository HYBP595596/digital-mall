package org.example.biyeshejibackend.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import org.example.biyeshejibackend.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;

/**
 * <p>
 * 子订单表
 * </p>
 *
 * @author digital-mall
 * @since 2026-11-16
 */
@Getter
@Setter
@TableName("oms_order_sub")
public class OmsOrderSub extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @TableField("sub_order_no")
    private String subOrderNo;

    @TableField("main_id")
    private Long mainId;

    @TableField("shop_id")
    private Long shopId;

    /**
     * 0待发货 1已发货 2已收货 3退款中 4已退款
     */
    @TableField("status")
    private Byte status;
}
