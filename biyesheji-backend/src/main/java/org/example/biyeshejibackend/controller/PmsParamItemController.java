package org.example.biyeshejibackend.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.biyeshejibackend.common.Result;
import org.example.biyeshejibackend.dto.ParamPanelVO;
import org.example.biyeshejibackend.entity.PmsParamItem;
import org.example.biyeshejibackend.entity.PmsParamTemplate;
import org.example.biyeshejibackend.service.PmsParamItemService;
import org.example.biyeshejibackend.service.PmsParamTemplateService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 参数项接口：筛选面板。
 */
@RestController
@RequestMapping("/pmsParamItem")
public class PmsParamItemController {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final PmsParamItemService paramItemService;
    private final PmsParamTemplateService paramTemplateService;

    public PmsParamItemController(PmsParamItemService paramItemService,
                                  PmsParamTemplateService paramTemplateService) {
        this.paramItemService = paramItemService;
        this.paramTemplateService = paramTemplateService;
    }

    /**
     * 筛选面板：某分类下的所有参数项 + 官方选项。
     * <p>
     * 路径：GET /pmsParamItem/panel/{categoryId}
     */
    @GetMapping("/panel/{categoryId}")
    public Result<List<ParamPanelVO>> panel(@PathVariable Long categoryId) {
        List<PmsParamTemplate> templates = paramTemplateService.list(
                new LambdaQueryWrapper<PmsParamTemplate>()
                        .eq(PmsParamTemplate::getCategoryId, categoryId));
        if (templates.isEmpty()) {
            return Result.success(List.of());
        }

        List<Long> tplIds = templates.stream().map(PmsParamTemplate::getId).toList();
        List<PmsParamItem> items = paramItemService.list(
                new LambdaQueryWrapper<PmsParamItem>()
                        .in(PmsParamItem::getTemplateId, tplIds)
                        .orderByAsc(PmsParamItem::getId));

        List<ParamPanelVO> result = items.stream().map(i -> {
            ParamPanelVO vo = new ParamPanelVO();
            vo.setParamItemId(i.getId());
            vo.setName(i.getName());
            vo.setIsGeneric(i.getIsGeneric() == null ? null : i.getIsGeneric().intValue());
            vo.setOptions(parseOptions(i.getOptionsJson()));
            return vo;
        }).toList();

        return Result.success(result);
    }

    /** options_json → List<String>，解析失败或无值时返回空列表 */
    private List<String> parseOptions(String optionsJson) {
        if (optionsJson == null || optionsJson.isBlank()) {
            return List.of();
        }
        try {
            return MAPPER.readValue(optionsJson,
                    MAPPER.getTypeFactory().constructCollectionType(List.class, String.class));
        } catch (Exception e) {
            return List.of();
        }
    }
}
