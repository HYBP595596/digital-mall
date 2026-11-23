package org.example.biyeshejibackend.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import org.example.biyeshejibackend.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;

/**
 * <p>
 * 入驻申请表
 * </p>
 *
 * @author digital-mall
 * @since 2026-11-16
 */
@Getter
@Setter
@TableName("ums_shop_apply")
public class UmsShopApply extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @TableField("user_id")
    private Long userId;

    @TableField("shop_name")
    private String shopName;

    /**
     * 身份证/营业执照号
     */
    @TableField("id_card")
    private String idCard;

    /**
     * 0待审核 1通过 2驳回
     */
    @TableField("status")
    private Byte status;

    /**
     * 驳回原因
     */
    @TableField("remark")
    private String remark;
}
