package org.example.biyeshejibackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 订单明细表 oms_order_item。
 * <p>
 * 记录订单里具体买了哪些商品，没有审计字段，因此<b>不继承 BaseEntity</b>。
 */
@Getter
@Setter
@TableName("oms_order_item")
public class OmsOrderItem {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 主订单 id */
    @TableField("main_id")
    private Long mainId;

    /** 子订单 id（按店铺拆分） */
    @TableField("sub_id")
    private Long subId;

    @TableField("sku_id")
    private Long skuId;

    @TableField("spu_id")
    private Long spuId;

    /** 下单时的 SKU 名称快照 */
    @TableField("sku_name")
    private String skuName;

    /** 下单时的 SKU 图片快照 */
    @TableField("sku_image")
    private String skuImage;

    /** 规格快照，JSON 字符串 */
    @TableField("spec_json")
    private String specJson;

    /** 下单时单价 */
    @TableField("price")
    private BigDecimal price;

    @TableField("quantity")
    private Integer quantity;

    /** 该明细实付金额 */
    @TableField("real_amount")
    private BigDecimal realAmount;
}
