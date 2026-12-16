package org.example.biyeshejibackend.dto;

import lombok.Data;

/**
 * 商品搜索请求。
 */
@Data
public class SearchRequest {

    /** 关键词，可空格分词 */
    private String keyword;

    private Long current = 1L;

    private Long size = 10L;
}
