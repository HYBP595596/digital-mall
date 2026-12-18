package org.example.biyeshejibackend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.example.biyeshejibackend.common.BizException;
import org.example.biyeshejibackend.dto.SpuAuditDTO;
import org.example.biyeshejibackend.dto.SpuPublishDTO;
import org.example.biyeshejibackend.entity.PmsParamItem;
import org.example.biyeshejibackend.entity.PmsSku;
import org.example.biyeshejibackend.entity.PmsSpu;
import org.example.biyeshejibackend.entity.PmsSpuParamValue;
import org.example.biyeshejibackend.entity.UmsShop;
import org.example.biyeshejibackend.mapper.PmsSpuMapper;
import org.example.biyeshejibackend.service.PmsParamItemService;
import org.example.biyeshejibackend.service.PmsSkuService;
import org.example.biyeshejibackend.service.PmsSpuParamValueService;
import org.example.biyeshejibackend.service.PmsSpuService;
import org.example.biyeshejibackend.service.PmsTagService;
import org.example.biyeshejibackend.service.UmsShopService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 商品SPU表 服务实现类
 * </p>
 *
 * @author digital-mall
 * @since 2026-11-16
 */
@Service
public class PmsSpuServiceImpl extends ServiceImpl<PmsSpuMapper, PmsSpu> implements PmsSpuService {

    private final UmsShopService umsShopService;
    private final PmsSkuService pmsSkuService;
    private final PmsSpuParamValueService pmsSpuParamValueService;
    private final PmsParamItemService pmsParamItemService;
    private final PmsTagService pmsTagService;

    public PmsSpuServiceImpl(UmsShopService umsShopService,
                             PmsSkuService pmsSkuService,
                             PmsSpuParamValueService pmsSpuParamValueService,
                             PmsParamItemService pmsParamItemService,
                             PmsTagService pmsTagService) {
        this.umsShopService = umsShopService;
        this.pmsSkuService = pmsSkuService;
        this.pmsSpuParamValueService = pmsSpuParamValueService;
        this.pmsParamItemService = pmsParamItemService;
        this.pmsTagService = pmsTagService;
    }

    @Override
    public boolean isPublic(Long spuId) {
        if (spuId == null) {
            return false;
        }
        return count(new LambdaQueryWrapper<PmsSpu>()
                .eq(PmsSpu::getId, spuId)
                .eq(PmsSpu::getAuditStatus, (byte) 1)
                .eq(PmsSpu::getStatus, (byte) 1)) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id, SpuAuditDTO dto) {
        if (id == null) {
            throw new BizException(400, "商品 id 不能为空");
        }
        if (dto == null || dto.getAuditStatus() == null) {
            throw new BizException(400, "审核状态不能为空");
        }
        int auditStatus = dto.getAuditStatus();
        if (auditStatus != 1 && auditStatus != 2) {
            throw new BizException(400, "状态只能是 1 通过 或 2 驳回");
        }
        // 驳回必须填原因（DTO 没 @NotBlank，否则通过时也会 400）
        if (auditStatus == 2 && (dto.getAuditReason() == null || dto.getAuditReason().isBlank())) {
            throw new BizException(400, "驳回必须填写原因");
        }

        PmsSpu existing = getById(id);
        if (existing == null) {
            throw new BizException(404, "商品不存在");
        }
        if (existing.getAuditStatus() == null || existing.getAuditStatus() != 0) {
            throw new BizException(400, "商品已审核或不存在");
        }

        int affected = baseMapper.update(null, new LambdaUpdateWrapper<PmsSpu>()
                .set(PmsSpu::getAuditStatus, (byte) auditStatus)
                .set(PmsSpu::getAuditReason, auditStatus == 2 ? dto.getAuditReason() : null)
                .set(PmsSpu::getStatus, (byte) (auditStatus == 1 ? 1 : 0))
                .eq(PmsSpu::getId, id)
                .eq(PmsSpu::getAuditStatus, (byte) 0));
        if (affected == 0) {
            throw new BizException(400, "商品已审核或不存在");
        }
    }

    // ==================== publish ====================
    @Override
    @Transactional(rollbackFor = Exception.class)
    public PmsSpu publish(Long userId, String role, SpuPublishDTO dto) {
        if (userId == null) {
            throw new BizException(401, "未登录");
        }
        if (dto == null) {
            throw new BizException(400, "参数不能为空");
        }
        if (dto.getSkuList() == null || dto.getSkuList().isEmpty()) {
            throw new BizException(400, "至少添加 1 个 SKU");
        }

        // 1. 参数项存在性校验 + 清洗（必须在 save(spu) 之前；同一 paramItemId 去重保留第一条）
        List<PmsSpuParamValue> paramValues = new ArrayList<>();
        if (dto.getParamValues() != null && !dto.getParamValues().isEmpty()) {
            Map<Long, String> pmap = new LinkedHashMap<>();
            for (SpuPublishDTO.ParamValueDTO pv : dto.getParamValues()) {
                if (pv == null || pv.getParamItemId() == null || pv.getParamValue() == null) {
                    continue;
                }
                String val = pv.getParamValue().trim();
                if (val.isEmpty()) {
                    continue;
                }
                if (val.length() > 50) {
                    throw new BizException(400, "参数值最多 50 字");
                }
                pmap.putIfAbsent(pv.getParamItemId(), val);
            }
            if (!pmap.isEmpty()) {
                List<PmsParamItem> items = pmsParamItemService.listByIds(pmap.keySet());
                if (items.size() != pmap.size()) {
                    throw new BizException(400, "参数项不存在");
                }
                for (Map.Entry<Long, String> e : pmap.entrySet()) {
                    PmsSpuParamValue v = new PmsSpuParamValue();
                    v.setParamItemId(e.getKey());
                    v.setParamValue(e.getValue());
                    paramValues.add(v);
                }
            }
        }

        // 2. 特点标签清洗（去空去重，长度 ≤50 —— pms_tag.name varchar(50)）
        List<String> featureTags = new ArrayList<>();
        if (dto.getFeatureTags() != null) {
            for (String t : dto.getFeatureTags()) {
                if (t == null || t.isBlank()) {
                    continue;
                }
                String name = t.trim();
                if (name.length() > 50) {
                    throw new BizException(400, "特点标签最多 50 字");
                }
                if (!featureTags.contains(name)) {
                    featureTags.add(name);
                }
            }
        }

        // 3. 店铺：商家自动取自己店铺；管理员必须传 shopId
        Long shopId;
        if ("ADMIN".equals(role)) {
            shopId = dto.getShopId();
            if (shopId == null) {
                throw new BizException(400, "请指定店铺 shopId");
            }
        } else {
            UmsShop shop = umsShopService.getOne(new LambdaQueryWrapper<UmsShop>()
                    .eq(UmsShop::getUserId, userId)
                    .orderByAsc(UmsShop::getId)
                    .last("LIMIT 1"), false);
            if (shop == null) {
                throw new BizException(400, "请先完成商家入驻");
            }
            shopId = shop.getId();
        }

        // 4. 价格区间：由 SKU 价格派生（防止前端篡改/遗漏导致首页“价格待定”）
        BigDecimal min = dto.getSkuList().stream()
                .map(SpuPublishDTO.SkuItemDTO::getPrice)
                .min(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);
        BigDecimal max = dto.getSkuList().stream()
                .map(SpuPublishDTO.SkuItemDTO::getPrice)
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);

        // 5. 强制待审、下架、销量归零
        PmsSpu spu = new PmsSpu();
        spu.setName(dto.getName().trim());
        spu.setSubtitle(dto.getSubtitle());
        spu.setCategoryId(dto.getCategoryId());
        spu.setBrandId(dto.getBrandId());
        spu.setMainImage(dto.getMainImage());
        spu.setImages(dto.getImages());
        spu.setDescription(dto.getDescription());
        spu.setMinPrice(min);
        spu.setMaxPrice(max);
        spu.setShopId(shopId);
        spu.setAuditStatus((byte) 0);
        spu.setStatus((byte) 0);
        spu.setSales(0);
        spu.setAuditReason(null);
        spu.setId(null);
        spu.setDeleted(null);
        save(spu);

        // 6. SKU（spuId/shopId 由后端强制，忽略前端可能传的值）
        List<PmsSku> skus = new ArrayList<>();
        for (SpuPublishDTO.SkuItemDTO s : dto.getSkuList()) {
            PmsSku sku = new PmsSku();
            sku.setSpuId(spu.getId());
            sku.setShopId(shopId);
            sku.setSkuCode(s.getSkuCode());
            sku.setSkuName(s.getSkuName().trim());
            sku.setSpecJson(s.getSpecJson());
            sku.setImage(s.getImage());
            sku.setPrice(s.getPrice());
            sku.setStock(s.getStock());
            sku.setVersion(0);
            sku.setDeleted(null);
            skus.add(sku);
        }
        pmsSkuService.saveBatch(skus);

        // 7. 参数值
        if (!paramValues.isEmpty()) {
            paramValues.forEach(v -> v.setSpuId(spu.getId()));
            pmsSpuParamValueService.saveBatch(paramValues);
        }

        // 8. 标签同步（参数值 → 官方/自定义标签 + 特点标签；先清旧关联再建新关联）
        pmsTagService.syncSpuTags(spu.getId(), paramValues, featureTags);

        return spu;
    }
}
