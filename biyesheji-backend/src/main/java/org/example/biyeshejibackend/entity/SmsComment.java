package org.example.biyeshejibackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 商品评价表 sms_comment。
 * <p>
 * 有 create_time 和 deleted，但<b>没有 update_time</b>，无法继承 BaseEntity
 * （BaseEntity 会多出一个不存在的 update_time 列导致 SQL 报错）。
 */
@Getter
@Setter
@TableName("sms_comment")
public class SmsComment {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("user_id")
    private Long userId;

    @TableField("spu_id")
    private Long spuId;

    @TableField("sku_id")
    private Long skuId;

    @TableField("order_id")
    private Long orderId;

    /** 评价内容 */
    @TableField("content")
    private String content;

    /** 评分 1-5 星 */
    @TableField("rating")
    private Integer rating;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("create_time")
    private LocalDateTime createTime;

    /** 逻辑删除：0 未删除，1 已删除（不返回给前端） */
    @JsonIgnore
    @TableLogic
    @TableField("deleted")
    private Integer deleted;
}
