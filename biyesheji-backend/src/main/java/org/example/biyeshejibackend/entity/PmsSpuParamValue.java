package org.example.biyeshejibackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/**
 * 商品参数值表 pms_spu_param_value。
 * <p>
 * 记录某个 SPU 的规格参数实际值（参数名定义在 pms_param_item），
 * 没有审计字段，因此<b>不继承 BaseEntity</b>。
 */
@Getter
@Setter
@TableName("pms_spu_param_value")
public class PmsSpuParamValue {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("spu_id")
    private Long spuId;

    /** 参数项 id，对应 pms_param_item.id */
    @TableField("param_item_id")
    private Long paramItemId;

    /** 参数值文本 */
    @TableField("param_value")
    private String paramValue;
}
