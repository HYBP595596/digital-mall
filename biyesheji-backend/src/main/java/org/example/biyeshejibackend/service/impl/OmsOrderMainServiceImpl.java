package org.example.biyeshejibackend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.biyeshejibackend.common.BizException;
import org.example.biyeshejibackend.dto.OrderDetailVO;
import org.example.biyeshejibackend.dto.OrderPayDTO;
import org.example.biyeshejibackend.dto.OrderPayVO;
import org.example.biyeshejibackend.dto.OrderSubVO;
import org.example.biyeshejibackend.dto.OrderSubmitDTO;
import org.example.biyeshejibackend.dto.OrderSubmitVO;
import org.example.biyeshejibackend.entity.OmsCart;
import org.example.biyeshejibackend.entity.OmsOrderItem;
import org.example.biyeshejibackend.entity.OmsOrderMain;
import org.example.biyeshejibackend.entity.OmsOrderSub;
import org.example.biyeshejibackend.entity.OmsPaymentTransaction;
import org.example.biyeshejibackend.entity.OmsRefundRecord;
import org.example.biyeshejibackend.entity.PmsSku;
import org.example.biyeshejibackend.entity.UmsAddress;
import org.example.biyeshejibackend.entity.UmsShop;
import org.example.biyeshejibackend.mapper.OmsOrderMainMapper;
import org.example.biyeshejibackend.mapper.OmsRefundRecordMapper;
import org.example.biyeshejibackend.mapper.PmsSkuMapper;
import org.example.biyeshejibackend.service.OmsCartService;
import org.example.biyeshejibackend.service.OmsOrderItemService;
import org.example.biyeshejibackend.service.OmsOrderMainService;
import org.example.biyeshejibackend.service.OmsOrderSubService;
import org.example.biyeshejibackend.service.OmsPaymentTransactionService;
import org.example.biyeshejibackend.service.PmsSkuService;
import org.example.biyeshejibackend.service.PmsSpuService;
import org.example.biyeshejibackend.service.UmsAddressService;
import org.example.biyeshejibackend.service.UmsShopService;
import org.example.biyeshejibackend.utils.UserContext;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 主订单服务实现（下单 / 模拟支付 / 取消 / 查询）。
 * <p>
 * 约定：
 * <ul>
 *   <li>userId 一律由 Controller 从 JWT 取，不信任前端；按订单号操作都校验归属（非本人统一 404 订单不存在）。</li>
 *   <li>下单：整车下单 → 按店铺拆子订单 → 条件扣库存（stock &gt;= qty，任一失败整体回滚）→ 清空购物车。</li>
 *   <li>支付 / 取消：条件更新状态（防并发重复支付、支付与取消竞争）。</li>
 *   <li>订单号：yyyyMMddHHmmss + 6 位随机（字符串，避免 JS 数字精度问题）。</li>
 * </ul>
 */
@Service
public class OmsOrderMainServiceImpl extends ServiceImpl<OmsOrderMainMapper, OmsOrderMain>
        implements OmsOrderMainService {

    private static final DateTimeFormatter ORDER_TIME_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final DateTimeFormatter TX_TIME_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final OmsCartService omsCartService;
    private final PmsSkuService pmsSkuService;
    private final PmsSkuMapper pmsSkuMapper;
    private final PmsSpuService pmsSpuService;
    private final UmsAddressService umsAddressService;
    private final OmsOrderSubService omsOrderSubService;
    private final OmsOrderItemService omsOrderItemService;
    private final OmsPaymentTransactionService omsPaymentTransactionService;
    private final UmsShopService umsShopService;
    private final OmsRefundRecordMapper refundRecordMapper;

    public OmsOrderMainServiceImpl(OmsCartService omsCartService,
                                   PmsSkuService pmsSkuService,
                                   PmsSkuMapper pmsSkuMapper,
                                   PmsSpuService pmsSpuService,
                                   UmsAddressService umsAddressService,
                                   OmsOrderSubService omsOrderSubService,
                                   OmsOrderItemService omsOrderItemService,
                                   OmsPaymentTransactionService omsPaymentTransactionService,
                                   UmsShopService umsShopService,
                                   OmsRefundRecordMapper refundRecordMapper) {
        this.omsCartService = omsCartService;
        this.pmsSkuService = pmsSkuService;
        this.pmsSkuMapper = pmsSkuMapper;
        this.pmsSpuService = pmsSpuService;
        this.umsAddressService = umsAddressService;
        this.omsOrderSubService = omsOrderSubService;
        this.omsOrderItemService = omsOrderItemService;
        this.omsPaymentTransactionService = omsPaymentTransactionService;
        this.umsShopService = umsShopService;
        this.refundRecordMapper = refundRecordMapper;
    }

    // ==================== submit ====================
    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderSubmitVO submit(Long userId, OrderSubmitDTO dto) {
        if (userId == null) {
            throw new BizException(401, "未登录");
        }
        if (dto == null || dto.getAddressId() == null) {
            throw new BizException(400, "请选择收货地址");
        }

        // 1. 取当前用户购物车（整车下单）
        List<OmsCart> carts = omsCartService.list(new LambdaQueryWrapper<OmsCart>()
                .eq(OmsCart::getUserId, userId)
                .orderByAsc(OmsCart::getId));
        if (carts.isEmpty()) {
            throw new BizException(400, "购物车为空");
        }

        // 2. 批量查 SKU 并逐项校验（SKU 存在、父 SPU 公开、数量合法）
        Set<Long> skuIds = carts.stream().map(OmsCart::getSkuId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        if (skuIds.isEmpty()) {
            throw new BizException(400, "购物车为空");
        }
        Map<Long, PmsSku> skuMap = pmsSkuService.listByIds(skuIds).stream()
                .collect(Collectors.toMap(PmsSku::getId, s -> s));
        for (OmsCart c : carts) {
            PmsSku sku = skuMap.get(c.getSkuId());
            if (sku == null) {
                throw new BizException(400, "商品已下架，请从购物车移除");
            }
            if (!pmsSpuService.isPublic(sku.getSpuId())) {
                throw new BizException(400, "商品已下架：" + sku.getSkuName());
            }
            if (c.getQuantity() == null || c.getQuantity() <= 0) {
                throw new BizException(400, "商品数量不正确：" + sku.getSkuName());
            }
        }

        // 3. 收货地址：存在 + 归属当前用户（水平越权校验）
        UmsAddress address = umsAddressService.getById(dto.getAddressId());
        if (address == null || !Objects.equals(address.getUserId(), userId)) {
            throw new BizException(400, "收货地址不存在");
        }

        // 4. 金额：freight / discount / refund 均 0，total = pay = Σ(price × qty)
        BigDecimal total = BigDecimal.ZERO;
        for (OmsCart c : carts) {
            PmsSku sku = skuMap.get(c.getSkuId());
            total = total.add(sku.getPrice().multiply(BigDecimal.valueOf(c.getQuantity())));
        }

        // 5. 主订单：订单号 = yyyyMMddHHmmss + 6 位随机；save 冲突（如逻辑删除旧行占用 uk_order_no）重试
        OmsOrderMain main = new OmsOrderMain();
        main.setUserId(userId);
        main.setTotalAmount(total);
        main.setPayAmount(total);
        main.setFreightAmount(BigDecimal.ZERO);
        main.setDiscountAmount(BigDecimal.ZERO);
        main.setRefundAmount(BigDecimal.ZERO);
        main.setStatus((byte) 0);
        main.setPayStatus((byte) 0);
        main.setVersion(0);
        main.setAddressSnapshot(buildAddressSnapshot(address));
        main.setRemark(dto.getRemark());
        boolean saved = false;
        for (int i = 0; i < 3; i++) {
            main.setId(null);
            main.setOrderNo(generateOrderNo());
            try {
                save(main);
                saved = true;
                break;
            } catch (DuplicateKeyException e) {
                if (i == 2) {
                    throw new BizException(500, "订单号生成失败，请重试");
                }
            }
        }
        if (!saved) {
            throw new BizException(500, "订单号生成失败，请重试");
        }

        // 6. 条件扣减库存：UPDATE ... SET stock = stock - qty WHERE stock >= qty；任一失败抛异常整体回滚
        for (OmsCart c : carts) {
            PmsSku sku = skuMap.get(c.getSkuId());
            int affected = pmsSkuMapper.update(null, new LambdaUpdateWrapper<PmsSku>()
                    .setSql("stock = stock - " + c.getQuantity() + ", version = version + 1")
                    .eq(PmsSku::getId, sku.getId())
                    .ge(PmsSku::getStock, c.getQuantity())
                    .eq(PmsSku::getDeleted, 0));
            if (affected == 0) {
                throw new BizException(400, "库存不足：" + sku.getSkuName());
            }
        }

        // 7. 按店铺拆子订单 + 写明细（skuImage 列 NOT NULL，NULL 用空串兜底）
        Map<Long, OmsOrderSub> subMap = new LinkedHashMap<>();
        for (OmsCart c : carts) {
            PmsSku sku = skuMap.get(c.getSkuId());
            Long shopId = sku.getShopId();
            OmsOrderSub sub = subMap.get(shopId);
            if (sub == null) {
                sub = new OmsOrderSub();
                sub.setSubOrderNo(main.getOrderNo() + "-" + shopId);
                sub.setMainId(main.getId());
                sub.setShopId(shopId);
                sub.setStatus((byte) 0);
                omsOrderSubService.save(sub);
                subMap.put(shopId, sub);
            }
            OmsOrderItem item = new OmsOrderItem();
            item.setMainId(main.getId());
            item.setSubId(sub.getId());
            item.setSkuId(sku.getId());
            item.setSpuId(sku.getSpuId());
            item.setSkuName(sku.getSkuName());
            item.setSkuImage(sku.getImage() == null ? "" : sku.getImage());
            item.setSpecJson(sku.getSpecJson());
            item.setPrice(sku.getPrice());
            item.setQuantity(c.getQuantity());
            item.setRealAmount(sku.getPrice().multiply(BigDecimal.valueOf(c.getQuantity())));
            omsOrderItemService.save(item);
        }

        // 8. 清空购物车（逻辑删除）
        omsCartService.clear(userId);

        OrderSubmitVO vo = new OrderSubmitVO();
        vo.setMainId(main.getId());
        vo.setOrderNo(main.getOrderNo());
        vo.setPayAmount(main.getPayAmount());
        return vo;
    }

    /** 订单号：yyyyMMddHHmmss + 6 位随机（100000~999999）；先查重，唯一索引冲突由 submit 重试兜底 */
    private String generateOrderNo() {
        for (int i = 0; i < 3; i++) {
            String no = ORDER_TIME_FMT.format(LocalDateTime.now())
                    + ThreadLocalRandom.current().nextInt(100000, 1000000);
            long cnt = count(new LambdaQueryWrapper<OmsOrderMain>().eq(OmsOrderMain::getOrderNo, no));
            if (cnt == 0) {
                return no;
            }
        }
        throw new BizException(500, "订单号生成失败，请重试");
    }

    /** 地址快照 JSON：receiver/phone/province/city/detailAddress */
    private String buildAddressSnapshot(UmsAddress a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("receiver", a.getReceiver());
        m.put("phone", a.getPhone());
        m.put("province", a.getProvince());
        m.put("city", a.getCity());
        m.put("detailAddress", a.getDetailAddress());
        try {
            return MAPPER.writeValueAsString(m);
        } catch (JsonProcessingException e) {
            throw new BizException(500, "地址快照生成失败");
        }
    }

    // ==================== pay ====================
    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderPayVO pay(Long userId, OrderPayDTO dto) {
        if (userId == null) {
            throw new BizException(401, "未登录");
        }
        String orderNo = dto == null ? null : dto.getOrderNo();
        if (orderNo == null || orderNo.isBlank()) {
            throw new BizException(400, "orderNo 不能为空");
        }
        String payMethod = dto.getPayMethod() == null ? "" : dto.getPayMethod().trim();
        if (!payMethod.isEmpty() && !"SIMULATED".equalsIgnoreCase(payMethod)) {
            throw new BizException(400, "暂不支持该支付方式（当前仅支持 SIMULATED）");
        }

        OmsOrderMain order = getByOrderNo(orderNo);
        if (order == null || !Objects.equals(order.getUserId(), userId)) {
            throw new BizException(404, "订单不存在");
        }
        if (order.getPayStatus() != null && order.getPayStatus() == 1) {
            throw new BizException(400, "订单已支付");
        }
        if (order.getStatus() != null && order.getStatus() == 5) {
            throw new BizException(400, "订单已取消");
        }

        // 条件更新：仅当 待付款(0) + 未支付(0) 才允许支付，防并发重复支付 / 与取消竞争
        LocalDateTime now = LocalDateTime.now();
        int affected = baseMapper.update(null, new LambdaUpdateWrapper<OmsOrderMain>()
                .set(OmsOrderMain::getStatus, (byte) 1)
                .set(OmsOrderMain::getPayStatus, (byte) 1)
                .set(OmsOrderMain::getPayTime, now)
                .eq(OmsOrderMain::getId, order.getId())
                .eq(OmsOrderMain::getStatus, (byte) 0)
                .eq(OmsOrderMain::getPayStatus, (byte) 0));
        if (affected == 0) {
            throw new BizException(400, "订单状态已变化，请刷新后重试");
        }

        // 支付成功流水：order_no = 主订单号（关联键），流水号放 transaction_id
        OmsPaymentTransaction tx = new OmsPaymentTransaction();
        tx.setOrderNo(order.getOrderNo());
        tx.setTransactionId("SIM" + TX_TIME_FMT.format(now)
                + ThreadLocalRandom.current().nextInt(1000, 10000));
        tx.setPayAmount(order.getPayAmount());
        tx.setPayStatus(1);
        tx.setCallbackContent("{\"payMethod\":\"SIMULATED\"}");
        tx.setCreateTime(now);
        omsPaymentTransactionService.save(tx);

        OrderPayVO vo = new OrderPayVO();
        vo.setOrderNo(order.getOrderNo());
        vo.setStatus(1);
        vo.setPayStatus(1);
        vo.setPayTime(now);
        return vo;
    }

    // ==================== myPage ====================
    @Override
    public IPage<OmsOrderMain> myPage(Long userId, long current, long size) {
        if (userId == null) {
            throw new BizException(401, "未登录");
        }
        return page(new Page<>(current <= 0 ? 1 : current, size <= 0 ? 10 : size),
                new LambdaQueryWrapper<OmsOrderMain>()
                        .eq(OmsOrderMain::getUserId, userId)
                        .orderByDesc(OmsOrderMain::getId));
    }

    // ==================== detail ====================
    @Override
    public OrderDetailVO detail(Long userId, String orderNo) {
        if (userId == null) {
            throw new BizException(401, "未登录");
        }
        OmsOrderMain main = getByOrderNo(orderNo);
        if (main == null || !Objects.equals(main.getUserId(), userId)) {
            throw new BizException(404, "订单不存在");
        }
        return buildDetail(main, listSubs(main.getId()), listItems(main.getId()));
    }

    // ==================== adminDetail ====================
    @Override
    public OrderDetailVO adminDetail(String orderNo) {
        OmsOrderMain main = getByOrderNo(orderNo);
        if (main == null) {
            throw new BizException(404, "订单不存在");
        }
        List<OmsOrderSub> subs = listSubs(main.getId());
        List<OmsOrderItem> items = listItems(main.getId());

        if ("MERCHANT".equals(UserContext.getRole())) {
            Long shopId = currentUserShopId();
            if (shopId == null) {
                throw new BizException(404, "订单不存在");
            }
            List<OmsOrderSub> mySubs = subs.stream()
                    .filter(s -> Objects.equals(s.getShopId(), shopId))
                    .toList();
            if (mySubs.isEmpty()) {
                throw new BizException(404, "订单不存在");
            }
            Set<Long> mySubIds = mySubs.stream().map(OmsOrderSub::getId).collect(Collectors.toSet());
            List<OmsOrderItem> myItems = items.stream()
                    .filter(it -> mySubIds.contains(it.getSubId()))
                    .toList();
            return buildDetail(main, mySubs, myItems);
        }
        return buildDetail(main, subs, items);
    }

    private List<OmsOrderSub> listSubs(Long mainId) {
        return omsOrderSubService.list(new LambdaQueryWrapper<OmsOrderSub>()
                .eq(OmsOrderSub::getMainId, mainId)
                .orderByAsc(OmsOrderSub::getId));
    }

    private List<OmsOrderItem> listItems(Long mainId) {
        return omsOrderItemService.list(new LambdaQueryWrapper<OmsOrderItem>()
                .eq(OmsOrderItem::getMainId, mainId)
                .orderByAsc(OmsOrderItem::getId));
    }

    /** 纯组装：main + subs（嵌套 items + 店铺名 + 最新退款记录） */
    private OrderDetailVO buildDetail(OmsOrderMain main,
                                      List<OmsOrderSub> subs,
                                      List<OmsOrderItem> items) {
        Set<Long> shopIds = subs.stream().map(OmsOrderSub::getShopId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, UmsShop> shopMap = shopIds.isEmpty() ? Map.of()
                : umsShopService.listByIds(shopIds).stream()
                        .collect(Collectors.toMap(UmsShop::getId, s -> s));

        // 每个子单最新一条退款记录（按 id 倒序取首条）；subOrderNos 为空不发空 IN
        List<String> subOrderNos = subs.stream()
                .map(OmsOrderSub::getSubOrderNo)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<String, OmsRefundRecord> refundMap = new HashMap<>();
        if (!subOrderNos.isEmpty()) {
            List<OmsRefundRecord> refunds = refundRecordMapper.selectList(
                    new LambdaQueryWrapper<OmsRefundRecord>()
                            .in(OmsRefundRecord::getSubOrderNo, subOrderNos)
                            .orderByDesc(OmsRefundRecord::getId));
            for (OmsRefundRecord r : refunds) {
                if (r.getSubOrderNo() != null) {
                    refundMap.putIfAbsent(r.getSubOrderNo(), r);
                }
            }
        }

        List<OrderSubVO> subVOs = new ArrayList<>();
        for (OmsOrderSub sub : subs) {
            OrderSubVO vo = new OrderSubVO();
            vo.setSubId(sub.getId());
            vo.setSubOrderNo(sub.getSubOrderNo());
            vo.setShopId(sub.getShopId());
            UmsShop shop = shopMap.get(sub.getShopId());
            vo.setShopName(shop != null ? shop.getShopName() : "店铺#" + sub.getShopId());
            vo.setStatus(sub.getStatus());
            vo.setItems(items.stream()
                    .filter(it -> Objects.equals(it.getSubId(), sub.getId()))
                    .toList());
            vo.setRefundRecord(refundMap.get(sub.getSubOrderNo()));
            subVOs.add(vo);
        }
        OrderDetailVO vo = new OrderDetailVO();
        vo.setMain(main);
        vo.setSubs(subVOs);
        return vo;
    }

    // ==================== cancel ====================
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long userId, String orderNo) {
        if (userId == null) {
            throw new BizException(401, "未登录");
        }
        if (orderNo == null || orderNo.isBlank()) {
            throw new BizException(400, "orderNo 不能为空");
        }
        OmsOrderMain order = getByOrderNo(orderNo);
        if (order == null || !Objects.equals(order.getUserId(), userId)) {
            throw new BizException(404, "订单不存在");
        }
        if (order.getPayStatus() != null && order.getPayStatus() == 1) {
            throw new BizException(400, "订单已支付，不能取消");
        }
        if (order.getStatus() != null && order.getStatus() == 5) {
            throw new BizException(400, "订单已取消");
        }

        // 条件更新：仅 待付款(0) + 未支付(0) 允许取消
        int affected = baseMapper.update(null, new LambdaUpdateWrapper<OmsOrderMain>()
                .set(OmsOrderMain::getStatus, (byte) 5)
                .set(OmsOrderMain::getCloseTime, LocalDateTime.now())
                .eq(OmsOrderMain::getId, order.getId())
                .eq(OmsOrderMain::getStatus, (byte) 0)
                .eq(OmsOrderMain::getPayStatus, (byte) 0));
        if (affected == 0) {
            throw new BizException(400, "订单状态已变化，请刷新后重试");
        }

        // 回补库存（若 SKU 已被逻辑删除则 affected=0，忽略）
        List<OmsOrderItem> items = omsOrderItemService.list(new LambdaQueryWrapper<OmsOrderItem>()
                .eq(OmsOrderItem::getMainId, order.getId()));
        for (OmsOrderItem item : items) {
            pmsSkuMapper.update(null, new LambdaUpdateWrapper<PmsSku>()
                    .setSql("stock = stock + " + item.getQuantity() + ", version = version + 1")
                    .eq(PmsSku::getId, item.getSkuId())
                    .eq(PmsSku::getDeleted, 0));
        }
    }

    // ==================== adminPage ====================
    @Override
    public IPage<OmsOrderMain> adminPage(long current, long size, Byte status) {
        long cur = current <= 0 ? 1 : current;
        long sz = size <= 0 ? 10 : size;
        LambdaQueryWrapper<OmsOrderMain> w = new LambdaQueryWrapper<>();
        if ("MERCHANT".equals(UserContext.getRole())) {
            Long shopId = currentUserShopId();
            if (shopId == null) {
                Page<OmsOrderMain> empty = new Page<>(cur, sz);
                empty.setTotal(0);
                empty.setRecords(List.of());
                return empty;
            }
            // 主订单无 shop_id：按子单 EXISTS 过滤本店
            w.apply("EXISTS (SELECT 1 FROM oms_order_sub s WHERE s.main_id = oms_order_main.id "
                    + "AND s.shop_id = {0} AND s.deleted = 0)", shopId);
        }
        if (status != null) {
            w.eq(OmsOrderMain::getStatus, status);
        }
        w.orderByDesc(OmsOrderMain::getId);
        return page(new Page<>(cur, sz), w);
    }

    private OmsOrderMain getByOrderNo(String orderNo) {
        if (orderNo == null || orderNo.isBlank()) {
            return null;
        }
        return getOne(new LambdaQueryWrapper<OmsOrderMain>()
                .eq(OmsOrderMain::getOrderNo, orderNo), false);
    }

    /** 当前登录商家的店铺 id；没有店铺返回 null（与 /pmsSpu/admin/page 取法一致） */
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
}
