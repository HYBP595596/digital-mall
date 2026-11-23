package org.example.biyeshejibackend.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import org.example.biyeshejibackend.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;

/**
 * <p>
 * 菜单权限表
 * </p>
 *
 * @author digital-mall
 * @since 2026-11-16
 */
@Getter
@Setter
@TableName("sys_menu")
public class SysMenu extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 父菜单ID
     */
    @TableField("parent_id")
    private Long parentId;

    /**
     * 菜单名称
     */
    @TableField("name")
    private String name;

    /**
     * 前端路由地址
     */
    @TableField("path")
    private String path;

    /**
     * 权限标识(如:pms:spu:list)
     */
    @TableField("perms")
    private String perms;

    /**
     * 0目录 1菜单 2按钮
     */
    @TableField("type")
    private Byte type;

    @TableField("icon")
    private String icon;

    @TableField("sort")
    private Integer sort;
}
