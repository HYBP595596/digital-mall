package org.example.biyeshejibackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 全局标签表 pms_tag。
 * <p>
 * name 全局唯一；没有 deleted 字段（物理删除）。
 * source_type：1=官方参数值 2=商家自定义参数值 3=商家特点标签。
 */
@Getter
@Setter
@TableName("pms_tag")
public class PmsTag {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 标签名，全局唯一 */
    private String name;

    /** 1=官方参数值 2=商家自定义参数值 3=商家特点标签 */
    @TableField("source_type")
    private Integer sourceType;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("create_time")
    private LocalDateTime createTime;
}
