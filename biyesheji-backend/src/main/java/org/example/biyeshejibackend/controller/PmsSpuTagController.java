package org.example.biyeshejibackend.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.example.biyeshejibackend.common.Result;
import org.example.biyeshejibackend.entity.PmsSpuTag;
import org.example.biyeshejibackend.entity.PmsTag;
import org.example.biyeshejibackend.service.PmsSpuService;
import org.example.biyeshejibackend.service.PmsSpuTagService;
import org.example.biyeshejibackend.service.PmsTagService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 商品-标签关联接口：详情页展示某商品的全部标签。
 */
@RestController
@RequestMapping("/pmsSpuTag")
public class PmsSpuTagController {

    private final PmsSpuTagService spuTagService;
    private final PmsTagService tagService;
    private final PmsSpuService pmsSpuService;

    public PmsSpuTagController(PmsSpuTagService spuTagService,
                               PmsTagService tagService,
                               PmsSpuService pmsSpuService) {
        this.spuTagService = spuTagService;
        this.tagService = tagService;
        this.pmsSpuService = pmsSpuService;
    }

    /**
     * 某商品的全部标签：GET /pmsSpuTag/spu/{spuId}
     * <p>
     * 只读公开接口：父 SPU 必须是已审核且已上架，否则返回空列表。
     */
    @GetMapping("/spu/{spuId}")
    public Result<List<PmsTag>> listBySpu(@PathVariable Long spuId) {
        if (!pmsSpuService.isPublic(spuId)) {
            return Result.success(List.of());
        }
        List<PmsSpuTag> links = spuTagService.list(
                new LambdaQueryWrapper<PmsSpuTag>().eq(PmsSpuTag::getSpuId, spuId));
        if (links.isEmpty()) {
            return Result.success(List.of());
        }
        List<Long> tagIds = links.stream().map(PmsSpuTag::getTagId).distinct().toList();
        List<PmsTag> tags = tagService.listByIds(tagIds);
        // 按 id 升序稳定输出
        tags.sort((a, b) -> Long.compare(
                a.getId() == null ? 0 : a.getId(),
                b.getId() == null ? 0 : b.getId()));
        return Result.success(tags);
    }
}
