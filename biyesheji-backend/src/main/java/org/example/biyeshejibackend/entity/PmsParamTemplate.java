package org.example.biyeshejibackend.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import org.example.biyeshejibackend.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;

/**
 * <p>
 * 参数模板表
 * </p>
 *
 * @author digital-mall
 * @since 2026-11-16
 */
@Getter
@Setter
@TableName("pms_param_template")
public class PmsParamTemplate extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @TableField("category_id")
    private Long categoryId;

    /**
     * 模板名称(如:手机模板)
     */
    @TableField("name")
    private String name;
}
