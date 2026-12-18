package org.example.biyeshejibackend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.example.biyeshejibackend.common.BizException;
import org.example.biyeshejibackend.dto.RefundAppealDTO;
import org.example.biyeshejibackend.dto.RefundApplyDTO;
import org.example.biyeshejibackend.dto.RefundAuditDTO;
import org.example.biyeshejibackend.dto.RefundPlatformDTO;
import org.example.biyeshejibackend.dto.RefundRecordVO;
import org.example.biyeshejibackend.entity.OmsOrderItem;
import org.example.biyeshejibackend.entity.OmsOrderMain;
import org.example.biyeshejibackend.entity.OmsOrderSub;
import org.example.biyeshejibackend.entity.OmsRefundRecord;
import org.example.biyeshejibackend.entity.UmsShop;
import org.example.biyeshejibackend.mapper.OmsOrderItemMapper;
import org.example.biyeshejibackend.mapper.OmsOrderMainMapper;
import org.example.biyeshejibackend.mapper.OmsOrderSubMapper;
import org.example.biyeshejibackend.mapper.OmsRefundRecordMapper;
import org.example.biyeshejibackend.service.OmsOrderSubService;
import org.example.biyeshejibackend.service.OmsRefundRecordService;
import org.example.biyeshejibackend.service.UmsShopService;
import org.example.biyeshejibackend.utils.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
public class OmsRefundRecordServiceImpl extends ServiceImpl<OmsRefundRecordMapper, OmsRefundRecord>
        implements OmsRefundRecordService {

    private static final DateTimeFormatter REFUND_TIME_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final OmsOrderMainMapper mainMapper;
    private final OmsOrderSubMapper subMapper;
    private final OmsOrderItemMapper itemMapper;
    private final OmsOrderSubService omsOrderSubService;
    private final UmsShopService umsShopService;

    public OmsRefundRecordServiceImpl(OmsOrderMainMapper mainMapper,
                                      OmsOrderSubMapper subMapper,
                                      OmsOrderItemMapper itemMapper,
                                      OmsOrderSubService omsOrderSubService,
                                      UmsShopService umsShopService) {
        this.mainMapper = mainMapper;
        this.subMapper = subMapper;
        this.itemMapper = itemMapper;
        this.omsOrderSubService = omsOrderSubService;
        this.umsShopService = umsShopService;
    }

    // ==================== apply ====================
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void apply(RefundApplyDTO dto) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BizException(401, "未登录");
        }
        OmsOrderSub sub0 = subMapper.selectById(dto.getSubId());
        if (sub0 == null) {
            throw new BizException(404, "子订单不存在");
        }
        // 加锁顺序：主单 → 子单（与 ship/confirm/audit 一致，避免死锁）
        OmsOrderMain main = lockMain(sub0.getMainId());
        OmsOrderSub sub = lockSub(dto.getSubId());
        if (main == null || sub == null) {
            throw new BizException(404, "子订单不存在");
        }
        // 归属校验：非本人统一 404，避免泄漏
        if (!Objects.equals(main.getUserId(), userId)) {
            throw new BizException(404, "子订单不存在");
        }
        if (main.getPayStatus() == null || main.getPayStatus() != 1) {
            throw new BizException(400, "订单未支付，不能申请退款");
        }
        if (main.getStatus() != null && main.getStatus() == 5) {
            throw new BizException(400, "订单已取消");
        }
        // 未结退款（0/2/3）阻塞再次申请：先于子单状态检查，重复申请统一提示已存在待处理退款
        long openCount = count(new LambdaQueryWrapper<OmsRefundRecord>()
                .eq(OmsRefundRecord::getSubOrderNo, sub.getSubOrderNo())
                .in(OmsRefundRecord::getStatus, (byte) 0, (byte) 2, (byte) 3));
        if (openCount > 0) {
            throw new BizException(400, "该子单已有待处理退款申请");
        }
        // 平台已裁决（5）为系统终态：拦截再次申请，走人工客服
        long rejectedByPlatform = count(new LambdaQueryWrapper<OmsRefundRecord>()
                .eq(OmsRefundRecord::getSubOrderNo, sub.getSubOrderNo())
                .eq(OmsRefundRecord::getStatus, (byte) 5));
        if (rejectedByPlatform > 0) {
            throw new BizException(400, "平台已裁决，如需申诉请联系客服");
        }
        Byte st = sub.getStatus();
        if (st == null || (st != 1 && st != 2)) {
            throw new BizException(400, "当前状态不能申请退款（" + subStatusText(st) + "）");
        }

        // 退款金额 = 该子单明细 real_amount 之和（全额）
        List<OmsOrderItem> items = itemMapper.selectList(new LambdaQueryWrapper<OmsOrderItem>()
                .eq(OmsOrderItem::getSubId, sub.getId()));
        BigDecimal amount = items.stream()
                .map(OmsOrderItem::getRealAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(400, "子订单金额异常，不能申请退款");
        }

        // 先条件更新子单 1/2 → 3，成功后再插入退款记录（失败抛异常整体回滚）
        int affected = subMapper.update(null, new LambdaUpdateWrapper<OmsOrderSub>()
                .set(OmsOrderSub::getStatus, (byte) 3)
                .eq(OmsOrderSub::getId, sub.getId())
                .in(OmsOrderSub::getStatus, (byte) 1, (byte) 2));
        if (affected == 0) {
            throw new BizException(400, "当前状态不能申请退款");
        }

        OmsRefundRecord rec = new OmsRefundRecord();
        rec.setSubOrderNo(sub.getSubOrderNo());
        rec.setRefundNo(generateRefundNo());
        rec.setRefundAmount(amount);
        rec.setReason(dto.getReason());
        rec.setStatus((byte) 0);
        rec.setPrevSubStatus(st);
        save(rec);

        omsOrderSubService.refreshMainStatus(main.getId());
    }

    // ==================== close（买家撤销/接受商家拒绝） ====================
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void close(Long id) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BizException(401, "未登录");
        }
        OmsRefundRecord rec = getById(id);
        if (rec == null) {
            throw new BizException(404, "退款申请不存在");
        }
        OmsOrderSub sub0 = findSubByOrderNo(rec.getSubOrderNo());
        if (sub0 == null) {
            throw new BizException(404, "退款申请不存在");
        }
        // 加锁顺序：主单 → 子单
        OmsOrderMain main = lockMain(sub0.getMainId());
        OmsOrderSub sub = lockSub(sub0.getId());
        if (main == null || sub == null || !Objects.equals(main.getUserId(), userId)) {
            throw new BizException(404, "退款申请不存在");
        }

        Byte recCurrentStatus = rec.getStatus();
        if (recCurrentStatus == null || (recCurrentStatus != 0 && recCurrentStatus != 2)) {
            throw new BizException(400, "当前状态不能关闭");
        }
        if (recCurrentStatus == 0 && rec.getPrevSubStatus() == null) {
            throw new BizException(400, "数据异常，请联系管理员");
        }

        int affected = baseMapper.update(null, new LambdaUpdateWrapper<OmsRefundRecord>()
                .set(OmsRefundRecord::getStatus, (byte) 6)
                .eq(OmsRefundRecord::getId, id)
                .in(OmsRefundRecord::getStatus, (byte) 0, (byte) 2));
        if (affected == 0) {
            throw new BizException(400, "当前状态不能关闭");
        }

        // 撤销待审核申请(status=0)时子单还是 3，需回退；接受商家拒绝(2)时子单已回退过，不动
        if (recCurrentStatus == 0) {
            int subAffected = subMapper.update(null, new LambdaUpdateWrapper<OmsOrderSub>()
                    .set(OmsOrderSub::getStatus, rec.getPrevSubStatus())
                    .eq(OmsOrderSub::getId, sub.getId())
                    .eq(OmsOrderSub::getStatus, (byte) 3));
            if (subAffected == 0) {
                throw new BizException(400, "当前状态不能关闭");
            }
            omsOrderSubService.refreshMainStatus(main.getId());
        }
    }

    // ==================== appeal（买家申诉，商家拒绝后） ====================
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void appeal(Long id, RefundAppealDTO dto) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BizException(401, "未登录");
        }
        OmsRefundRecord rec = getById(id);
        if (rec == null) {
            throw new BizException(404, "退款申请不存在");
        }
        OmsOrderSub sub0 = findSubByOrderNo(rec.getSubOrderNo());
        if (sub0 == null) {
            throw new BizException(404, "退款申请不存在");
        }
        // 加锁顺序：主单 → 子单
        OmsOrderMain main = lockMain(sub0.getMainId());
        OmsOrderSub sub = lockSub(sub0.getId());
        if (main == null || sub == null || !Objects.equals(main.getUserId(), userId)) {
            throw new BizException(404, "退款申请不存在");
        }
        if (rec.getStatus() == null || rec.getStatus() != 2) {
            throw new BizException(400, "当前状态不能申诉");
        }
        Byte subSt = sub.getStatus();
        if (subSt == null || (subSt != 1 && subSt != 2)) {
            throw new BizException(400, "当前子单状态不能申诉");
        }

        // 记录 2 → 3，同时把 prev_sub_status 刷新为申诉前当前子单状态
        int affected = baseMapper.update(null, new LambdaUpdateWrapper<OmsRefundRecord>()
                .set(OmsRefundRecord::getStatus, (byte) 3)
                .set(OmsRefundRecord::getAppealReason, dto.getAppealReason())
                .set(OmsRefundRecord::getPrevSubStatus, subSt)
                .eq(OmsRefundRecord::getId, id)
                .eq(OmsRefundRecord::getStatus, (byte) 2));
        if (affected == 0) {
            throw new BizException(400, "当前状态不能申诉");
        }
        int subAffected = subMapper.update(null, new LambdaUpdateWrapper<OmsOrderSub>()
                .set(OmsOrderSub::getStatus, (byte) 3)
                .eq(OmsOrderSub::getId, sub.getId())
                .in(OmsOrderSub::getStatus, (byte) 1, (byte) 2));
        if (subAffected == 0) {
            throw new BizException(400, "当前子单状态不能申诉");
        }
        omsOrderSubService.refreshMainStatus(main.getId());
    }

    // ==================== audit（商家审核） ====================
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id, RefundAuditDTO dto) {
        if (dto.getStatus() == 2 && isBlank(dto.getMerchantReply())) {
            throw new BizException(400, "拒绝必须填写原因");
        }
        OmsRefundRecord rec = getById(id);
        if (rec == null) {
            throw new BizException(404, "退款申请不存在");
        }
        OmsOrderSub sub0 = findSubByOrderNo(rec.getSubOrderNo());
        if (sub0 == null) {
            throw new BizException(404, "退款申请不存在");
        }
        // 加锁顺序：主单 → 子单
        OmsOrderMain main = lockMain(sub0.getMainId());
        OmsOrderSub sub = lockSub(sub0.getId());
        if (main == null || sub == null) {
            throw new BizException(404, "退款申请不存在");
        }
        // 商家只能审核本店子单的退款；非本店/无店统一 404
        Long myShopId = currentShopId();
        if (myShopId == null || !Objects.equals(sub.getShopId(), myShopId)) {
            throw new BizException(404, "退款申请不存在");
        }
        if (rec.getStatus() == null || rec.getStatus() != 0) {
            throw new BizException(400, "当前状态不能审核");
        }

        boolean approve = dto.getStatus() == 1;
        int affected = baseMapper.update(null, new LambdaUpdateWrapper<OmsRefundRecord>()
                .set(OmsRefundRecord::getStatus, approve ? (byte) 1 : (byte) 2)
                .set(OmsRefundRecord::getMerchantReply, dto.getMerchantReply())
                .eq(OmsRefundRecord::getId, id)
                .eq(OmsRefundRecord::getStatus, (byte) 0));
        if (affected == 0) {
            throw new BizException(400, "当前状态不能审核");
        }

        if (approve) {
            int subAffected = subMapper.update(null, new LambdaUpdateWrapper<OmsOrderSub>()
                    .set(OmsOrderSub::getStatus, (byte) 4)
                    .eq(OmsOrderSub::getId, sub.getId())
                    .eq(OmsOrderSub::getStatus, (byte) 3));
            if (subAffected == 0) {
                throw new BizException(400, "当前状态不能审核");
            }
            mainMapper.update(null, new LambdaUpdateWrapper<OmsOrderMain>()
                    .setSql("refund_amount = COALESCE(refund_amount, 0) + {0}", rec.getRefundAmount())
                    .eq(OmsOrderMain::getId, main.getId()));
        } else {
            if (rec.getPrevSubStatus() == null) {
                throw new BizException(400, "数据异常，请联系管理员");
            }
            int subAffected = subMapper.update(null, new LambdaUpdateWrapper<OmsOrderSub>()
                    .set(OmsOrderSub::getStatus, rec.getPrevSubStatus())
                    .eq(OmsOrderSub::getId, sub.getId())
                    .eq(OmsOrderSub::getStatus, (byte) 3));
            if (subAffected == 0) {
                throw new BizException(400, "当前状态不能审核");
            }
        }
        omsOrderSubService.refreshMainStatus(main.getId());
    }

    // ==================== platform（平台裁决，管理员） ====================
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void platform(Long id, RefundPlatformDTO dto) {
        if (dto.getStatus() == 5 && isBlank(dto.getAdminReply())) {
            throw new BizException(400, "拒绝必须填写原因");
        }
        OmsRefundRecord rec = getById(id);
        if (rec == null) {
            throw new BizException(404, "退款申请不存在");
        }
        OmsOrderSub sub0 = findSubByOrderNo(rec.getSubOrderNo());
        if (sub0 == null) {
            throw new BizException(404, "退款申请不存在");
        }
        // 加锁顺序：主单 → 子单；管理员不校验店铺归属
        OmsOrderMain main = lockMain(sub0.getMainId());
        OmsOrderSub sub = lockSub(sub0.getId());
        if (main == null || sub == null) {
            throw new BizException(404, "退款申请不存在");
        }
        if (rec.getStatus() == null || rec.getStatus() != 3) {
            throw new BizException(400, "当前状态不能裁决");
        }

        boolean approve = dto.getStatus() == 4;
        int affected = baseMapper.update(null, new LambdaUpdateWrapper<OmsRefundRecord>()
                .set(OmsRefundRecord::getStatus, approve ? (byte) 4 : (byte) 5)
                .set(OmsRefundRecord::getAdminReply, dto.getAdminReply())
                .eq(OmsRefundRecord::getId, id)
                .eq(OmsRefundRecord::getStatus, (byte) 3));
        if (affected == 0) {
            throw new BizException(400, "当前状态不能裁决");
        }

        if (approve) {
            int subAffected = subMapper.update(null, new LambdaUpdateWrapper<OmsOrderSub>()
                    .set(OmsOrderSub::getStatus, (byte) 4)
                    .eq(OmsOrderSub::getId, sub.getId())
                    .eq(OmsOrderSub::getStatus, (byte) 3));
            if (subAffected == 0) {
                throw new BizException(400, "当前状态不能裁决");
            }
            mainMapper.update(null, new LambdaUpdateWrapper<OmsOrderMain>()
                    .setSql("refund_amount = COALESCE(refund_amount, 0) + {0}", rec.getRefundAmount())
                    .eq(OmsOrderMain::getId, main.getId()));
        } else {
            if (rec.getPrevSubStatus() == null) {
                throw new BizException(400, "数据异常，请联系管理员");
            }
            int subAffected = subMapper.update(null, new LambdaUpdateWrapper<OmsOrderSub>()
                    .set(OmsOrderSub::getStatus, rec.getPrevSubStatus())
                    .eq(OmsOrderSub::getId, sub.getId())
                    .eq(OmsOrderSub::getStatus, (byte) 3));
            if (subAffected == 0) {
                throw new BizException(400, "当前状态不能裁决");
            }
        }
        omsOrderSubService.refreshMainStatus(main.getId());
    }

    // ==================== myPage ====================
    @Override
    public IPage<RefundRecordVO> myPage(long current, long size) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BizException(401, "未登录");
        }
        long cur = current <= 0 ? 1 : current;
        long sz = size <= 0 ? 10 : size;
        // oms_refund_record 无 user_id：userId → 主单 → 子单 → sub_order_no
        List<OmsOrderMain> mains = mainMapper.selectList(new LambdaQueryWrapper<OmsOrderMain>()
                .eq(OmsOrderMain::getUserId, userId));
        if (mains.isEmpty()) {
            return emptyVoPage(cur, sz);
        }
        List<Long> mainIds = mains.stream().map(OmsOrderMain::getId).toList();
        List<OmsOrderSub> subs = subMapper.selectList(new LambdaQueryWrapper<OmsOrderSub>()
                .in(OmsOrderSub::getMainId, mainIds)
                .orderByAsc(OmsOrderSub::getId));
        List<String> subOrderNos = subs.stream()
                .map(OmsOrderSub::getSubOrderNo)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (subOrderNos.isEmpty()) {
            return emptyVoPage(cur, sz);
        }
        IPage<OmsRefundRecord> page = page(new Page<>(cur, sz),
                new LambdaQueryWrapper<OmsRefundRecord>()
                        .in(OmsRefundRecord::getSubOrderNo, subOrderNos)
                        .orderByDesc(OmsRefundRecord::getId));
        return toVoPage(page);
    }

    // ==================== adminPage ====================
    @Override
    public IPage<RefundRecordVO> adminPage(long current, long size, Byte status) {
        long cur = current <= 0 ? 1 : current;
        long sz = size <= 0 ? 10 : size;
        LambdaQueryWrapper<OmsRefundRecord> w = new LambdaQueryWrapper<>();
        if (status != null) {
            w.eq(OmsRefundRecord::getStatus, status);
        }
        if ("MERCHANT".equals(UserContext.getRole())) {
            Long shopId = currentShopId();
            if (shopId == null) {
                return emptyVoPage(cur, sz);
            }
            List<OmsOrderSub> shopSubs = subMapper.selectList(new LambdaQueryWrapper<OmsOrderSub>()
                    .eq(OmsOrderSub::getShopId, shopId)
                    .orderByAsc(OmsOrderSub::getId));
            List<String> subOrderNos = shopSubs.stream()
                    .map(OmsOrderSub::getSubOrderNo)
                    .filter(Objects::nonNull)
                    .distinct()
                    .toList();
            if (subOrderNos.isEmpty()) {
                return emptyVoPage(cur, sz);
            }
            w.in(OmsRefundRecord::getSubOrderNo, subOrderNos);
        }
        w.orderByDesc(OmsRefundRecord::getId);
        IPage<OmsRefundRecord> page = page(new Page<>(cur, sz), w);
        return toVoPage(page);
    }

    // ==================== 列表 VO 组装 ====================
    private IPage<RefundRecordVO> emptyVoPage(long cur, long sz) {
        Page<RefundRecordVO> p = new Page<>(cur, sz);
        p.setTotal(0);
        return p;
    }

    private IPage<RefundRecordVO> toVoPage(IPage<OmsRefundRecord> page) {
        List<OmsRefundRecord> records = page.getRecords();
        Page<RefundRecordVO> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        if (records.isEmpty()) {
            out.setRecords(List.of());
            return out;
        }
        Set<String> subOrderNos = records.stream()
                .map(OmsRefundRecord::getSubOrderNo)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<String, OmsOrderSub> subMap = new HashMap<>();
        if (!subOrderNos.isEmpty()) {
            List<OmsOrderSub> subs = subMapper.selectList(new LambdaQueryWrapper<OmsOrderSub>()
                    .in(OmsOrderSub::getSubOrderNo, subOrderNos)
                    .orderByAsc(OmsOrderSub::getId));
            for (OmsOrderSub s : subs) {
                if (s.getSubOrderNo() != null) {
                    subMap.putIfAbsent(s.getSubOrderNo(), s);
                }
            }
        }
        Set<Long> mainIds = subMap.values().stream()
                .map(OmsOrderSub::getMainId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, OmsOrderMain> mainMap = new HashMap<>();
        if (!mainIds.isEmpty()) {
            for (OmsOrderMain m : mainMapper.selectList(new LambdaQueryWrapper<OmsOrderMain>()
                    .in(OmsOrderMain::getId, mainIds))) {
                mainMap.put(m.getId(), m);
            }
        }
        Set<Long> shopIds = subMap.values().stream()
                .map(OmsOrderSub::getShopId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, UmsShop> shopMap = new HashMap<>();
        if (!shopIds.isEmpty()) {
            for (UmsShop shop : umsShopService.listByIds(shopIds)) {
                shopMap.put(shop.getId(), shop);
            }
        }

        List<RefundRecordVO> vos = new ArrayList<>(records.size());
        for (OmsRefundRecord r : records) {
            RefundRecordVO vo = new RefundRecordVO();
            vo.setId(r.getId());
            vo.setRefundNo(r.getRefundNo());
            vo.setSubOrderNo(r.getSubOrderNo());
            vo.setRefundAmount(r.getRefundAmount());
            vo.setReason(r.getReason());
            vo.setStatus(r.getStatus() == null ? null : r.getStatus().intValue());
            vo.setPrevSubStatus(r.getPrevSubStatus() == null ? null : r.getPrevSubStatus().intValue());
            vo.setMerchantReply(r.getMerchantReply());
            vo.setAppealReason(r.getAppealReason());
            vo.setAdminReply(r.getAdminReply());
            vo.setCreateTime(r.getCreateTime());
            OmsOrderSub sub = subMap.get(r.getSubOrderNo());
            if (sub != null) {
                OmsOrderMain main = mainMap.get(sub.getMainId());
                vo.setOrderNo(main == null ? null : main.getOrderNo());
                UmsShop shop = shopMap.get(sub.getShopId());
                vo.setShopName(shop == null ? null : shop.getShopName());
            }
            vos.add(vo);
        }
        out.setRecords(vos);
        return out;
    }

    // ==================== 工具 ====================
    private OmsOrderMain lockMain(Long mainId) {
        return mainMapper.selectOne(new LambdaQueryWrapper<OmsOrderMain>()
                .eq(OmsOrderMain::getId, mainId)
                .last("FOR UPDATE"));
    }

    private OmsOrderSub lockSub(Long subId) {
        return subMapper.selectOne(new LambdaQueryWrapper<OmsOrderSub>()
                .eq(OmsOrderSub::getId, subId)
                .last("FOR UPDATE"));
    }

    private OmsOrderSub findSubByOrderNo(String subOrderNo) {
        return subMapper.selectOne(new LambdaQueryWrapper<OmsOrderSub>()
                .eq(OmsOrderSub::getSubOrderNo, subOrderNo)
                .orderByAsc(OmsOrderSub::getId)
                .last("LIMIT 1"));
    }

    private Long currentShopId() {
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

    private String generateRefundNo() {
        return "RF" + LocalDateTime.now().format(REFUND_TIME_FMT)
                + ThreadLocalRandom.current().nextInt(100000, 1000000);
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private String subStatusText(Byte status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case 0 -> "待发货";
            case 1 -> "已发货";
            case 2 -> "已收货";
            case 3 -> "退款中";
            case 4 -> "已退款";
            default -> "未知";
        };
    }
}
