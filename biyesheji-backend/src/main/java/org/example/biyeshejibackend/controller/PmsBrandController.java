package org.example.biyeshejibackend.controller;

import org.example.biyeshejibackend.common.Result;
import org.example.biyeshejibackend.entity.PmsBrand;
import org.example.biyeshejibackend.service.PmsBrandService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 品牌接口：列表 / 详情。
 */
@RestController
@RequestMapping("/pmsBrand")
public class PmsBrandController {

    private final PmsBrandService pmsBrandService;

    public PmsBrandController(PmsBrandService pmsBrandService) {
        this.pmsBrandService = pmsBrandService;
    }

    /** 全部品牌 */
    @GetMapping
    public Result<List<PmsBrand>> list() {
        return Result.success(pmsBrandService.list());
    }

    /** 品牌详情 */
    @GetMapping("/{id}")
    public Result<PmsBrand> detail(@PathVariable Long id) {
        PmsBrand brand = pmsBrandService.getById(id);
        return brand == null ? Result.error(404, "品牌不存在") : Result.success(brand);
    }
}
