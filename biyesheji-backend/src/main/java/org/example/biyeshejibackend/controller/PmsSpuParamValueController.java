package org.example.biyeshejibackend.controller;

import org.example.biyeshejibackend.common.Result;
import org.example.biyeshejibackend.dto.SpuParamValueVO;
import org.example.biyeshejibackend.service.PmsSpuParamValueService;
import org.example.biyeshejibackend.service.PmsSpuService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 商品参数值接口：详情页参数表。
 */
@RestController
@RequestMapping("/pmsSpuParamValue")
public class PmsSpuParamValueController {

    private final PmsSpuParamValueService spuParamValueService;
    private final PmsSpuService pmsSpuService;

    public PmsSpuParamValueController(PmsSpuParamValueService spuParamValueService,
                                      PmsSpuService pmsSpuService) {
        this.spuParamValueService = spuParamValueService;
        this.pmsSpuService = pmsSpuService;
    }

    /**
     * 按 SPU 查参数值 + 参数名：GET /pmsSpuParamValue/spu/{spuId}
     * <p>
     * 公开接口：父 SPU 必须是已审核且已上架，否则返回空列表（不暴露待审/下架商品信息）。
     */
    @GetMapping("/spu/{spuId}")
    public Result<List<SpuParamValueVO>> listBySpu(@PathVariable Long spuId) {
        if (!pmsSpuService.isPublic(spuId)) {
            return Result.success(List.of());
        }
        return Result.success(spuParamValueService.listBySpuIdWithName(spuId));
    }
}
