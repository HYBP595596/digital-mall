package org.example.biyeshejibackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/**
 * 商品详情表 pms_spu_detail。
 * <p>
 * 该表只有 {@code spu_id} 和 {@code detail_html} 两列，主键是 spu_id 且非自增，
 * 与 SPU 是 1:1 关系，因此<b>不继承 BaseEntity</b>（没有 id / create_time / update_time / deleted）。
 */
@Getter
@Setter
@TableName("pms_spu_detail")
public class PmsSpuDetail {

    /** 主键，非自增，插入时手动指定 */
    @TableId(value = "spu_id", type = IdType.INPUT)
    private Long spuId;

    /** 富文本详情 */
    @TableField("detail_html")
    private String detailHtml;
}
