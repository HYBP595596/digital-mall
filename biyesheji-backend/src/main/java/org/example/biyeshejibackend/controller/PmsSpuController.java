package org.example.biyeshejibackend.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.validation.Valid;
import org.example.biyeshejibackend.common.BizException;
import org.example.biyeshejibackend.common.RequireRole;
import org.example.biyeshejibackend.common.Result;
import org.example.biyeshejibackend.common.annotation.Log;
import org.example.biyeshejibackend.dto.SearchRequest;
import org.example.biyeshejibackend.dto.SpuAuditDTO;
import org.example.biyeshejibackend.dto.SpuFilterRequest;
import org.example.biyeshejibackend.entity.PmsSpu;
import org.example.biyeshejibackend.entity.UmsShop;
import org.example.biyeshejibackend.service.PmsSpuService;
import org.example.biyeshejibackend.service.UmsShopService;
import org.example.biyeshejibackend.utils.UserContext;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Objects;

/**
 * 商品 SPU 接口。
 */
@RestController
@RequestMapping("/pmsSpu")
public class PmsSpuController {

    private final PmsSpuService pmsSpuService;
    private final UmsShopService umsShopService;

    public PmsSpuController(PmsSpuService pmsSpuService, UmsShopService umsShopService) {
        this.pmsSpuService = pmsSpuService;
        this.umsShopService = umsShopService;
    }

    /**
     * 公开列表：只返回已审核通过且已上架的商品。
     * <p>
     * 匿名可读（白名单 GET）。因为白名单在拦截器里直接放行、不解析 token，
     * Controller 无法区分匿名/登录，所以公开读接口一律只返回公开商品；
     * 管理/商家端看全部请走 {@code GET /pmsSpu/admin/page}。
     */
    @GetMapping
    public Result<List<PmsSpu>> list() {
        return Result.success(pmsSpuService.list(publicSpuWrapper(null, null)));
    }

    /**
     * 公开分页 + 关键字/分类筛选：只返回已审核通过且已上架的商品。
     * 路径：/pmsSpu/page?current=1&size=10&keyword=手机&categoryId=1
     */
    @GetMapping("/page")
    public Result<IPage<PmsSpu>> page(@RequestParam(defaultValue = "1") long current,
                                      @RequestParam(defaultValue = "10") long size,
                                      @RequestParam(required = false) String keyword,
                                      @RequestParam(required = false) Long categoryId) {
        LambdaQueryWrapper<PmsSpu> w = publicSpuWrapper(keyword, categoryId);
        return Result.success(pmsSpuService.page(new Page<>(current, size), w));
    }

    /**
     * 公开商品详情：只返回已审核通过且已上架的商品，否则 404。
     * <p>
     * 注意：路径 /pmsSpu/admin/page 是两段，不会命中白名单里的 /pmsSpu/{id}（单段）。
     */
    @GetMapping("/{id}")
    public Result<PmsSpu> detail(@PathVariable Long id) {
        PmsSpu spu = pmsSpuService.getOne(
                publicSpuWrapper(null, null).eq(PmsSpu::getId, id), false);
        return spu == null ? Result.error(404, "商品不存在：" + id) : Result.success(spu);
    }

    /**
     * 管理/商家端商品分页：不过滤审核/上架状态，可看全部（含待审/下架）。
     * <p>
     * 不在匿名白名单；ADMIN 看全部，MERCHANT 只看自己店铺的商品（按 JWT userId 查 ums_shop）。
     * 可选 {@code auditStatus} 过滤：待审列表用 {@code ?auditStatus=0}（商品审核复用同一接口）。
     */
    @RequireRole({"ADMIN", "MERCHANT"})
    @GetMapping("/admin/page")
    public Result<IPage<PmsSpu>> adminPage(@RequestParam(defaultValue = "1") long current,
                                           @RequestParam(defaultValue = "10") long size,
                                           @RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) Byte auditStatus) {
        LambdaQueryWrapper<PmsSpu> w = new LambdaQueryWrapper<>();
        if ("MERCHANT".equals(UserContext.getRole())) {
            Long shopId = currentUserShopId();
            if (shopId == null) {
                Page<PmsSpu> empty = new Page<>(current, size);
                empty.setTotal(0);
                empty.setRecords(List.of());
                return Result.success(empty);
            }
            w.eq(PmsSpu::getShopId, shopId);
        }
        if (auditStatus != null) {
            w.eq(PmsSpu::getAuditStatus, auditStatus);
        }
        if (keyword != null && !keyword.isBlank()) {
            w.like(PmsSpu::getName, keyword);
        }
        w.orderByDesc(PmsSpu::getId);
        return Result.success(pmsSpuService.page(new Page<>(current, size), w));
    }

    /**
     * 公开读接口的统一查询条件：已审核通过（audit_status=1）且已上架（status=1）。
     */
    private LambdaQueryWrapper<PmsSpu> publicSpuWrapper(String keyword, Long categoryId) {
        LambdaQueryWrapper<PmsSpu> w = new LambdaQueryWrapper<PmsSpu>()
                .eq(PmsSpu::getAuditStatus, (byte) 1)
                .eq(PmsSpu::getStatus, (byte) 1);
        if (keyword != null && !keyword.isBlank()) {
            w.like(PmsSpu::getName, keyword);
        }
        if (categoryId != null) {
            // 与 filter 一致：大类 + 直接子类
            w.and(c -> c
                    .eq(PmsSpu::getCategoryId, categoryId)
                    .or().apply("category_id IN (SELECT id FROM pms_category "
                            + "WHERE deleted = 0 AND parent_id = {0})", categoryId));
        }
        w.orderByDesc(PmsSpu::getSales).orderByDesc(PmsSpu::getId);
        return w;
    }

    /** 当前登录商家（MERCHANT）的店铺 id；没有店铺返回 null */
    private Long currentUserShopId() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return null;
        }
        UmsShop shop = umsShopService.getOne(new LambdaQueryWrapper<UmsShop>()
                .eq(UmsShop::getUserId, userId)
                .orderByAsc(UmsShop::getId)
                .last("LIMIT 1"), false);
        return shop == null ? null : shop.getId();
    }

    // 水平越权校验（原 TODO(P2) 已在此收紧）：
    //   商家（非 ADMIN）的 create/update/delete/publish 一律以 ums_shop 中当前用户的店铺为准，
    //   忽略请求体里的 shopId；update/delete 校验原商品 shopId 归属，不通过统一 404「商品不存在」。
    //   商家写入强制 audit_status=0、status=0（待审核），防止绕过审核直接上架。

    /** 新增商品（管理员 / 商家；商家强制待审 + 自动归属自己店铺） */
    @RequireRole({"ADMIN", "MERCHANT"})
    @PostMapping
    @Log(title = "新增商品", businessType = 1)
    public Result<PmsSpu> create(@RequestBody PmsSpu spu) {
        if (!"ADMIN".equals(UserContext.getRole())) {
            UmsShop shop = currentShop();
            if (shop == null) {
                throw new BizException(400, "请先完成商家入驻");
            }
            spu.setShopId(shop.getId());          // 忽略请求体 shopId
            spu.setAuditStatus((byte) 0);
            spu.setStatus((byte) 0);
            spu.setSales(0);
            spu.setAuditReason(null);
        } else if (spu.getShopId() == null) {
            throw new BizException(400, "请指定店铺 shopId");
        }
        spu.setId(null);
        spu.setDeleted(null);
        pmsSpuService.save(spu);
        return Result.success(spu);
    }

    /** 修改商品（管理员 / 商家；商家只能改自己店、编辑后重新待审、不能改销量/删除标记） */
    @RequireRole({"ADMIN", "MERCHANT"})
    @PutMapping("/{id}")
    @Log(title = "修改商品", businessType = 2)
    public Result<?> update(@PathVariable Long id, @RequestBody PmsSpu spu) {
        if (!"ADMIN".equals(UserContext.getRole())) {
            PmsSpu existing = pmsSpuService.getById(id);
            UmsShop shop = currentShop();
            if (existing == null || shop == null
                    || !Objects.equals(existing.getShopId(), shop.getId())) {
                throw new BizException(404, "商品不存在");
            }
            spu.setId(id);
            spu.setShopId(existing.getShopId());     // 不允许改店
            spu.setAuditStatus((byte) 0);            // 编辑后重新待审
            spu.setStatus((byte) 0);
            spu.setAuditReason(null);                // 清旧驳回原因
            spu.setSales(existing.getSales());       // 销量不可篡改
            spu.setDeleted(existing.getDeleted());   // 删除标记不可篡改
        } else {
            spu.setId(id);
        }
        pmsSpuService.updateById(spu);
        return Result.success();
    }

    /** 删除商品（管理员 / 商家；逻辑删除；商家只能删自己店） */
    @RequireRole({"ADMIN", "MERCHANT"})
    @DeleteMapping("/{id}")
    @Log(title = "删除商品", businessType = 3)
    public Result<?> delete(@PathVariable Long id) {
        if (!"ADMIN".equals(UserContext.getRole())) {
            PmsSpu existing = pmsSpuService.getById(id);
            UmsShop shop = currentShop();
            if (existing == null || shop == null
                    || !Objects.equals(existing.getShopId(), shop.getId())) {
                throw new BizException(404, "商品不存在");
            }
        }
        pmsSpuService.removeById(id);
        return Result.success();
    }

    /**
     * 发布商品（商家端 / 管理员）：强制待审、下架、销量归零。
     * <p>
     * 商家：shopId 自动取当前用户的 ums_shop（忽略请求体），未入驻返回 400；
     * 管理员：必须显式传 shopId。
     */
    @RequireRole({"ADMIN", "MERCHANT"})
    @PostMapping("/publish")
    @Log(title = "发布商品", businessType = 1)
    public Result<PmsSpu> publish(@RequestBody PmsSpu spu) {
        if (!"ADMIN".equals(UserContext.getRole())) {
            UmsShop shop = currentShop();
            if (shop == null) {
                throw new BizException(400, "请先完成商家入驻");
            }
            spu.setShopId(shop.getId());
        } else if (spu.getShopId() == null) {
            throw new BizException(400, "请指定店铺 shopId");
        }
        spu.setId(null);
        spu.setDeleted(null);
        spu.setAuditStatus((byte) 0);
        spu.setStatus((byte) 0);
        spu.setSales(0);
        spu.setAuditReason(null);
        pmsSpuService.save(spu);
        return Result.success(spu);
    }

    /**
     * 商品审核（仅管理员）：通过(1) → 已审核且上架；驳回(2) → 已驳回且下架，驳回必须填原因。
     * 只允许审核待审商品（条件更新 WHERE audit_status=0 防重复审核）。
     */
    @RequireRole({"ADMIN"})
    @PostMapping("/audit/{id}")
    @Log(title = "商品审核", businessType = 4)
    public Result<?> audit(@PathVariable Long id, @Valid @RequestBody SpuAuditDTO dto) {
        pmsSpuService.audit(id, dto);
        return Result.success();
    }

    /** 当前登录用户的店铺（商家）；没有店铺返回 null */
    private UmsShop currentShop() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return null;
        }
        return umsShopService.getOne(new LambdaQueryWrapper<UmsShop>()
                .eq(UmsShop::getUserId, userId)
                .orderByAsc(UmsShop::getId)
                .last("LIMIT 1"), false);
    }

    /**
     * 商品筛选：分类（含子类） + 参数条件（AND） + 标签关键词（模糊）。
     * <p>
     * 只返回已审核通过（audit_status=1）且上架（status=1）的商品。
     * 白名单只放 GET，所以该 POST 接口需要登录。
     */
    @PostMapping("/filter")
    public Result<IPage<PmsSpu>> filter(@RequestBody SpuFilterRequest req) {
        LambdaQueryWrapper<PmsSpu> w = new LambdaQueryWrapper<PmsSpu>()
                .eq(PmsSpu::getAuditStatus, (byte) 1)
                .eq(PmsSpu::getStatus, (byte) 1);

        if (req.getCategoryId() != null) {
            Long categoryId = req.getCategoryId();
            // 大类 + 直接子类一并包含（当前分类树两层）
            w.and(c -> c
                    .eq(PmsSpu::getCategoryId, categoryId)
                    .or().apply("category_id IN (SELECT id FROM pms_category WHERE deleted = 0 AND parent_id = {0})",
                            categoryId));
        }

        // 参数条件：每个条件一个 EXISTS（条件之间 AND）
        if (req.getParams() != null) {
            for (SpuFilterRequest.ParamCond cond : req.getParams()) {
                if (cond == null || cond.getParamItemName() == null || cond.getValue() == null) {
                    continue;
                }
                w.apply("EXISTS (SELECT 1 FROM pms_spu_param_value v "
                                + "JOIN pms_param_item i ON i.id = v.param_item_id "
                                + "WHERE v.spu_id = pms_spu.id AND i.name = {0} AND v.param_value = {1})",
                        cond.getParamItemName(), cond.getValue());
            }
        }

        // 标签关键词（模糊，AND 到上面的条件）
        if (req.getTagKeyword() != null && !req.getTagKeyword().isBlank()) {
            String like = "%" + req.getTagKeyword().trim() + "%";
            w.apply("EXISTS (SELECT 1 FROM pms_spu_tag st "
                    + "JOIN pms_tag t ON t.id = st.tag_id "
                    + "WHERE st.spu_id = pms_spu.id AND t.name LIKE {0})", like);
        }

        w.orderByDesc(PmsSpu::getSales).orderByDesc(PmsSpu::getId);
        long current = req.getCurrent() == null ? 1L : req.getCurrent();
        long size = req.getSize() == null ? 10L : req.getSize();
        return Result.success(pmsSpuService.page(new Page<>(current, size), w));
    }

    /**
     * 商品搜索：关键词可空格分词，词与词 AND；每个词匹配 5 个来源（名字 / 副标题 / 分类名 / 参数值 / 标签）。
     * <p>
     * 只返回已审核通过且上架的商品。POST 接口需要登录。
     */
    @PostMapping("/search")
    public Result<IPage<PmsSpu>> search(@RequestBody SearchRequest req) {
        LambdaQueryWrapper<PmsSpu> w = new LambdaQueryWrapper<PmsSpu>()
                .eq(PmsSpu::getAuditStatus, (byte) 1)
                .eq(PmsSpu::getStatus, (byte) 1);

        String kw = req.getKeyword() == null ? "" : req.getKeyword().trim();
        if (!kw.isEmpty()) {
            for (String word : kw.split("\\s+")) {
                if (word.isBlank()) {
                    continue;
                }
                String like = "%" + word + "%";
                w.and(q -> q
                        .like(PmsSpu::getName, word)
                        .or().like(PmsSpu::getSubtitle, word)
                        // 分类名（含父分类名命中的子分类）
                        .or().apply("category_id IN ("
                                + "SELECT id FROM pms_category WHERE deleted = 0 AND name LIKE {0}"
                                + " UNION "
                                + "SELECT c.id FROM pms_category c "
                                + "JOIN pms_category p ON c.parent_id = p.id "
                                + "WHERE c.deleted = 0 AND p.deleted = 0 AND p.name LIKE {0})", like)
                        // 参数值（官方 + 自定义）
                        .or().apply("EXISTS (SELECT 1 FROM pms_spu_param_value v "
                                + "WHERE v.spu_id = pms_spu.id AND v.param_value LIKE {0})", like)
                        // 标签
                        .or().apply("EXISTS (SELECT 1 FROM pms_spu_tag st "
                                + "JOIN pms_tag t ON t.id = st.tag_id "
                                + "WHERE st.spu_id = pms_spu.id AND t.name LIKE {0})", like));
            }
        }

        w.orderByDesc(PmsSpu::getSales).orderByDesc(PmsSpu::getId);
        long current = req.getCurrent() == null ? 1L : req.getCurrent();
        long size = req.getSize() == null ? 10L : req.getSize();
        return Result.success(pmsSpuService.page(new Page<>(current, size), w));
    }
}
