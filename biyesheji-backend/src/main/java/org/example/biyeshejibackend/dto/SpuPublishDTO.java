package org.example.biyeshejibackend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 发布商品请求体：一次提交 SPU + SKU + 参数值 + 特点标签。
 * <p>
 * 由 {@code POST /pmsSpu/publish} 接收，Service 事务内创建全部数据并调用 syncSpuTags。
 */
@Data
public class SpuPublishDTO {

    @NotBlank(message = "商品名称不能为空")
    @Size(max = 100, message = "商品名称最多 100 字")
    private String name;

    @Size(max = 200, message = "副标题最多 200 字")
    private String subtitle;

    @NotNull(message = "请选择分类")
    private Long categoryId;

    private Long brandId;

    @Size(max = 255, message = "主图地址最多 255 字")
    private String mainImage;

    @Size(max = 2000, message = "图集长度最多 2000 字")
    private String images;

    private String description;

    /** 仅 ADMIN 使用：ADMIN 发布必须指定店铺；商家忽略此字段（自动取自己店铺） */
    private Long shopId;

    @NotEmpty(message = "至少添加 1 个 SKU")
    @Valid
    private List<SkuItemDTO> skuList;

    @Valid
    private List<ParamValueDTO> paramValues;

    /** 商家特点标签（去空去重后 ≤50 字） */
    private List<@Size(max = 50, message = "特点标签最多 50 字") String> featureTags;

    /** SKU 行 */
    @Data
    public static class SkuItemDTO {

        @Size(max = 64, message = "SKU 编码最多 64 字")
        private String skuCode;

        @NotBlank(message = "SKU 名称不能为空")
        @Size(max = 100, message = "SKU 名称最多 100 字")
        private String skuName;

        @NotBlank(message = "SKU 规格 JSON 不能为空")
        @Size(max = 500, message = "SKU 规格 JSON 最多 500 字")
        private String specJson;

        @Size(max = 255, message = "SKU 图片地址最多 255 字")
        private String image;

        @NotNull(message = "SKU 价格不能为空")
        @DecimalMin(value = "0.01", message = "SKU 价格必须大于 0")
        private BigDecimal price;

        @NotNull(message = "SKU 库存不能为空")
        @Min(value = 0, message = "SKU 库存不能小于 0")
        private Integer stock;
    }

    /** 参数值行 */
    @Data
    public static class ParamValueDTO {

        @NotNull(message = "参数项不能为空")
        private Long paramItemId;

        @NotBlank(message = "参数值不能为空")
        @Size(max = 50, message = "参数值最多 50 字")
        private String paramValue;
    }
}
