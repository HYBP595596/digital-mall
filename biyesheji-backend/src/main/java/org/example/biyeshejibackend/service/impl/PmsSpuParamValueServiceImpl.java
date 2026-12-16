package org.example.biyeshejibackend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.example.biyeshejibackend.dto.SpuParamValueVO;
import org.example.biyeshejibackend.entity.PmsParamItem;
import org.example.biyeshejibackend.entity.PmsSpuParamValue;
import org.example.biyeshejibackend.mapper.PmsSpuParamValueMapper;
import org.example.biyeshejibackend.service.PmsParamItemService;
import org.example.biyeshejibackend.service.PmsSpuParamValueService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 商品参数值表 服务实现类。
 */
@Service
public class PmsSpuParamValueServiceImpl extends ServiceImpl<PmsSpuParamValueMapper, PmsSpuParamValue>
        implements PmsSpuParamValueService {

    private final PmsParamItemService paramItemService;

    public PmsSpuParamValueServiceImpl(PmsParamItemService paramItemService) {
        this.paramItemService = paramItemService;
    }

    @Override
    public List<SpuParamValueVO> listBySpuIdWithName(Long spuId) {
        if (spuId == null) {
            return List.of();
        }
        List<PmsSpuParamValue> values = list(
                new LambdaQueryWrapper<PmsSpuParamValue>()
                        .eq(PmsSpuParamValue::getSpuId, spuId));
        if (values.isEmpty()) {
            return List.of();
        }

        Set<Long> itemIds = values.stream()
                .map(PmsSpuParamValue::getParamItemId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, PmsParamItem> itemMap = itemIds.isEmpty()
                ? Map.of()
                : paramItemService.listByIds(itemIds).stream()
                        .collect(Collectors.toMap(PmsParamItem::getId, i -> i));

        return values.stream().map(v -> {
            SpuParamValueVO vo = new SpuParamValueVO();
            vo.setParamItemId(v.getParamItemId());
            PmsParamItem item = itemMap.get(v.getParamItemId());
            vo.setName(item == null ? null : item.getName());
            vo.setParamValue(v.getParamValue());
            // 不在官方选项里 → 自定义值
            boolean isCustom = item != null && item.getOptionsJson() != null
                    && !item.getOptionsJson().contains("\"" + v.getParamValue() + "\"");
            vo.setIsCustom(isCustom);
            return vo;
        }).toList();
    }
}
