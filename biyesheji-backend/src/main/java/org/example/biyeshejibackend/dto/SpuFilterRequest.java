package org.example.biyeshejibackend.dto;

import lombok.Data;

import java.util.List;

/**
 * 商品筛选请求。
 */
@Data
public class SpuFilterRequest {

    private Long categoryId;

    /** 参数筛选：每个条件 AND */
    private List<ParamCond> params;

    /** 标签关键词（模糊，AND 到参数条件上） */
    private String tagKeyword;

    private Long current = 1L;

    private Long size = 10L;

    /** 单个参数条件：参数名 + 取值 */
    @Data
    public static class ParamCond {
        /** 用 name 传，前端不关心 id */
        private String paramItemName;
        private String value;
    }
}
