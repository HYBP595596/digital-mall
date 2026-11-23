package org.example.biyeshejibackend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.example.biyeshejibackend.common.Result;
import org.example.biyeshejibackend.entity.PmsCategory;
import org.example.biyeshejibackend.service.PmsCategoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 商品分类接口。
 * <p>
 * 前端统一走 /api 前缀，由 Vite 代理去掉后转发到这里，所以后端路径不带 /api。
 */
@RestController
@RequestMapping("/categories")
public class PmsCategoryController {

    private final PmsCategoryService pmsCategoryService;

    public PmsCategoryController(PmsCategoryService pmsCategoryService) {
        this.pmsCategoryService = pmsCategoryService;
    }

    /** 全部分类 */
    @GetMapping
    public Result<List<PmsCategory>> list() {
        return Result.success(pmsCategoryService.listAll());
    }

    /** 分页查询：/categories/page?current=1&size=10 */
    @GetMapping("/page")
    public Result<IPage<PmsCategory>> page(@RequestParam(defaultValue = "1") long current,
                                           @RequestParam(defaultValue = "10") long size) {
        return Result.success(pmsCategoryService.page(new Page<>(current, size)));
    }

    /** 按 id 查询 */
    @GetMapping("/{id}")
    public Result<PmsCategory> detail(@PathVariable Long id) {
        PmsCategory category = pmsCategoryService.getById(id);
        return category == null ? Result.error(404, "分类不存在：" + id) : Result.success(category);
    }
}
