package org.example.biyeshejibackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/**
 * 商品-标签关联表 pms_spu_tag（多对多中间表）。
 */
@Getter
@Setter
@TableName("pms_spu_tag")
public class PmsSpuTag {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long spuId;

    private Long tagId;
}
