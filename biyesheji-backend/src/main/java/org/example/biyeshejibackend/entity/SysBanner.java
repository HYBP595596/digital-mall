package org.example.biyeshejibackend.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import org.example.biyeshejibackend.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;

/**
 * <p>
 * 轮播图表
 * </p>
 *
 * @author digital-mall
 * @since 2026-11-16
 */
@Getter
@Setter
@TableName("sys_banner")
public class SysBanner extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @TableField("title")
    private String title;

    @TableField("image_url")
    private String imageUrl;

    @TableField("target_url")
    private String targetUrl;

    /**
     * 1首页轮播 2分类横幅
     */
    @TableField("position")
    private Byte position;

    @TableField("sort")
    private Integer sort;

    @TableField("status")
    private Byte status;
}
