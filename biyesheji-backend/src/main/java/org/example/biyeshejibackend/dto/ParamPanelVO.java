package org.example.biyeshejibackend.dto;

import lombok.Data;

import java.util.List;

/**
 * 筛选面板的一项：参数项 + 它的官方选项。
 */
@Data
public class ParamPanelVO {

    private Long paramItemId;

    private String name;

    /** 官方选项值（前端渲染下拉/多选） */
    private List<String> options;

    /** 0=通用参数 1=规格参数（用于生成 SKU） */
    private Integer isGeneric;
}
