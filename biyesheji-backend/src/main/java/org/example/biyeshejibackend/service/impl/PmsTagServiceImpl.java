package org.example.biyeshejibackend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.example.biyeshejibackend.entity.PmsParamItem;
import org.example.biyeshejibackend.entity.PmsSpuParamValue;
import org.example.biyeshejibackend.entity.PmsSpuTag;
import org.example.biyeshejibackend.entity.PmsTag;
import org.example.biyeshejibackend.mapper.PmsTagMapper;
import org.example.biyeshejibackend.service.PmsParamItemService;
import org.example.biyeshejibackend.service.PmsSpuTagService;
import org.example.biyeshejibackend.service.PmsTagService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 全局标签服务实现。
 */
@Service
public class PmsTagServiceImpl extends ServiceImpl<PmsTagMapper, PmsTag>
        implements PmsTagService {

    private final PmsSpuTagService spuTagService;
    private final PmsParamItemService paramItemService;

    public PmsTagServiceImpl(PmsSpuTagService spuTagService,
                             @Lazy PmsParamItemService paramItemService) {
        this.spuTagService = spuTagService;
        this.paramItemService = paramItemService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void syncSpuTags(Long spuId, List<PmsSpuParamValue> paramValues,
                            List<String> featureTags) {
        if (spuId == null) {
            return;
        }
        // 1. 清掉旧关联（tag 本身不删）
        spuTagService.remove(new LambdaQueryWrapper<PmsSpuTag>()
                .eq(PmsSpuTag::getSpuId, spuId));

        Set<Long> tagIds = new HashSet<>();

        // 2. 参数值 → 标签（每个 param_value 变成一条 tag）
        if (paramValues != null && !paramValues.isEmpty()) {
            Set<Long> itemIds = new HashSet<>();
            paramValues.forEach(v -> itemIds.add(v.getParamItemId()));
            itemIds.remove(null);
            List<PmsParamItem> items = itemIds.isEmpty()
                    ? List.of()
                    : paramItemService.listByIds(itemIds);
            // itemId -> optionsJson
            Map<Long, String> itemOptions = new HashMap<>();
            items.forEach(i -> itemOptions.put(i.getId(), i.getOptionsJson()));

            for (PmsSpuParamValue v : paramValues) {
                String val = v.getParamValue();
                if (val == null || val.isBlank()) {
                    continue;
                }
                String optionsJson = itemOptions.get(v.getParamItemId());
                // 值在 options_json 里 → 官方参数值(1)；否则 → 商家自定义参数值(2)
                boolean isOfficial = optionsJson != null && optionsJson.contains("\"" + val + "\"");
                int sourceType = isOfficial ? 1 : 2;
                tagIds.add(findOrCreate(val.trim(), sourceType));
            }
        }

        // 3. 商家特点标签
        if (featureTags != null) {
            for (String ft : featureTags) {
                if (ft == null || ft.isBlank()) {
                    continue;
                }
                tagIds.add(findOrCreate(ft.trim(), 3));
            }
        }

        // 4. 建立新关联
        List<PmsSpuTag> links = new ArrayList<>();
        for (Long tagId : tagIds) {
            PmsSpuTag st = new PmsSpuTag();
            st.setSpuId(spuId);
            st.setTagId(tagId);
            links.add(st);
        }
        if (!links.isEmpty()) {
            spuTagService.saveBatch(links);
        }
    }

    /** 查或建标签，返回 tag id（name 全局唯一，有 uk_name 兜底） */
    private Long findOrCreate(String name, int sourceType) {
        PmsTag existing = getOne(new LambdaQueryWrapper<PmsTag>()
                .eq(PmsTag::getName, name).last("LIMIT 1"));
        if (existing != null) {
            return existing.getId();
        }
        PmsTag t = new PmsTag();
        t.setName(name);
        t.setSourceType(sourceType);
        save(t);
        return t.getId();
    }

    @Override
    public List<PmsTag> search(String keyword, int limit) {
        if (keyword == null || keyword.isBlank()) {
            return List.of();
        }
        int safeLimit = Math.max(1, Math.min(limit, 50));
        return list(new LambdaQueryWrapper<PmsTag>()
                .like(PmsTag::getName, keyword.trim())
                .last("LIMIT " + safeLimit));
    }
}
