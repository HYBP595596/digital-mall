package org.example.biyeshejibackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商品分类表 pms_category。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pms_category")
public class PmsCategory extends BaseEntity {

    /** 父分类 id，顶级为 0 */
    private Long parentId;

    /** 分类名称 */
    private String name;

    /** 层级：1 一级，2 二级…… */
    private Integer level;

    /** 图标地址 */
    private String icon;

    /** 排序值，越小越靠前 */
    private Integer sort;
}
