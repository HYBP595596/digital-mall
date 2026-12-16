package org.example.biyeshejibackend.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.example.biyeshejibackend.common.Result;
import org.example.biyeshejibackend.entity.PmsSku;
import org.example.biyeshejibackend.service.PmsSkuService;
import org.example.biyeshejibackend.service.PmsSpuService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 商品 SKU 接口：详情页规格选择区（公开只读）。
 * <p>
 * 只读白名单 GET（LoginInterceptor.PUBLIC_GET_PATTERNS），父 SPU 未公开时返回空列表。
 */
@RestController
@RequestMapping("/pmsSku")
public class PmsSkuController {

    private final PmsSkuService pmsSkuService;
    private final PmsSpuService pmsSpuService;

    public PmsSkuController(PmsSkuService pmsSkuService, PmsSpuService pmsSpuService) {
        this.pmsSkuService = pmsSkuService;
        this.pmsSpuService = pmsSpuService;
    }

    /**
     * 某商品的 SKU 列表：GET /pmsSku/spu/{spuId}
     * <p>
     * 父 SPU 必须是已审核且已上架，否则返回空列表（不暴露待审/下架商品的 SKU）。
     */
    @GetMapping("/spu/{spuId}")
    public Result<List<PmsSku>> listBySpu(@PathVariable Long spuId) {
        if (!pmsSpuService.isPublic(spuId)) {
            return Result.success(List.of());
        }
        return Result.success(pmsSkuService.list(
                new LambdaQueryWrapper<PmsSku>()
                        .eq(PmsSku::getSpuId, spuId)
                        .orderByAsc(PmsSku::getId)));
    }
}
