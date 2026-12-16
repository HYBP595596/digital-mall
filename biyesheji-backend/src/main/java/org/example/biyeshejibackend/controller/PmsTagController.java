package org.example.biyeshejibackend.controller;

import org.example.biyeshejibackend.common.Result;
import org.example.biyeshejibackend.entity.PmsTag;
import org.example.biyeshejibackend.service.PmsTagService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 全局标签接口。
 */
@RestController
@RequestMapping("/pmsTag")
public class PmsTagController {

    private final PmsTagService pmsTagService;

    public PmsTagController(PmsTagService pmsTagService) {
        this.pmsTagService = pmsTagService;
    }

    /**
     * 标签模糊搜索（自动补全用）。
     * 路径：GET /pmsTag/search?keyword=双空间&limit=10
     */
    @GetMapping("/search")
    public Result<List<PmsTag>> search(@RequestParam String keyword,
                                       @RequestParam(defaultValue = "10") int limit) {
        return Result.success(pmsTagService.search(keyword, limit));
    }
}
