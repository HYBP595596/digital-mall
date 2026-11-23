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
 * 商品SPU表
 * </p>
 *
 * @author digital-mall
 * @since 2026-11-16
 */
@Getter
@Setter
@TableName("pms_spu")
public class PmsSpu extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @TableField("shop_id")
    private Long shopId;

    @TableField("category_id")
    private Long categoryId;

    @TableField("brand_id")
    private Long brandId;

    @TableField("name")
    private String name;

    @TableField("subtitle")
    private String subtitle;

    @TableField("main_image")
    private String mainImage;

    /**
     * 图集JSON数组
     */
    @TableField("images")
    private String images;

    @TableField("description")
    private String description;

    @TableField("min_price")
    private BigDecimal minPrice;

    @TableField("max_price")
    private BigDecimal maxPrice;

    @TableField("sales")
    private Integer sales;

    /**
     * 0待审 1通过 2驳回
     */
    @TableField("audit_status")
    private Byte auditStatus;

    @TableField("audit_reason")
    private String auditReason;

    /**
     * 0下架 1上架
     */
    @TableField("status")
    private Byte status;
}
