package org.example.biyeshejibackend.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import org.example.biyeshejibackend.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;

/**
 * <p>
 * 参数项表
 * </p>
 *
 * @author digital-mall
 * @since 2026-11-16
 */
@Getter
@Setter
@TableName("pms_param_item")
public class PmsParamItem extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @TableField("template_id")
    private Long templateId;

    /**
     * 参数名(如:CPU)
     */
    @TableField("name")
    private String name;

    /**
     * 1通用 0规格(用于生成SKU)
     */
    @TableField("is_generic")
    private Byte isGeneric;

    /**
     * 平台预定义的选项值，JSON 数组字符串，如 ["骁龙8","天玑9200"]
     */
    @TableField("options_json")
    private String optionsJson;
}
