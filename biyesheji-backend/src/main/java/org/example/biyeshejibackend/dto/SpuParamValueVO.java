package org.example.biyeshejibackend.dto;

import lombok.Data;

/**
 * 详情页参数表的一行：参数名 + 参数值。
 */
@Data
public class SpuParamValueVO {

    private Long paramItemId;

    /** param_item.name */
    private String name;

    private String paramValue;

    /** 值是否不在官方选项里（前端可显示"自定义"标签） */
    private Boolean isCustom;
}
