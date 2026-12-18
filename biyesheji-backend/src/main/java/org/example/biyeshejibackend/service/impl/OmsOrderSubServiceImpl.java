package org.example.biyeshejibackend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.example.biyeshejibackend.common.BizException;
import org.example.biyeshejibackend.entity.OmsOrderMain;
import org.example.biyeshejibackend.entity.OmsOrderSub;
import org.example.biyeshejibackend.entity.OmsRefundRecord;
import org.example.biyeshejibackend.entity.UmsShop;
import org.example.biyeshejibackend.mapper.OmsOrderMainMapper;
import org.example.biyeshejibackend.mapper.OmsOrderSubMapper;
import org.example.biyeshejibackend.mapper.OmsRefundRecordMapper;
import org.example.biyeshejibackend.service.OmsOrderSubService;
import org.example.biyeshejibackend.service.UmsShopService;
import org.example.biyeshejibackend.utils.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
public class OmsOrderSubServiceImpl extends ServiceImpl<OmsOrderSubMapper, OmsOrderSub>
        implements OmsOrderSubService {

    private final OmsOrderMainMapper mainMapper;
    private final UmsShopService umsShopService;
    private final OmsRefundRecordMapper refundRecordMapper;

    public OmsOrderSubServiceImpl(OmsOrderMainMapper mainMapper,
                                  UmsShopService umsShopService,
                                  OmsRefundRecordMapper refundRecordMapper) {
        this.mainMapper = mainMapper;
        this.umsShopService = umsShopService;
        this.refundRecordMapper = refundRecordMapper;
    }

    @Override
    public List<OmsOrderSub> listByMainId(Long mainId) {
        return list(new LambdaQueryWrapper<OmsOrderSub>()
                .eq(OmsOrderSub::getMainId, mainId)
                .orderByAsc(OmsOrderSub::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void ship(Long subId) {
        if (subId == null) {
            throw new BizException(400, "子订单 id 不能为空");
        }
        OmsOrderSub sub = getById(subId);
        if (sub == null) {
            throw new BizException(404, "子订单不存在");
        }
        // 商家只能发自己店铺的子单；非本店与不存在统一返回 404，避免泄漏
        Long shopId = currentShopId();
        if (shopId == null || !Objects.equals(sub.getShopId(), shopId)) {
            throw new BizException(404, "子订单不存在");
        }

        // 先锁主单，再锁子单（统一加锁顺序，避免并发死锁）
        OmsOrderMain main = lockMain(sub.getMainId());
        if (main == null) {
            throw new BizException(404, "子订单不存在");
        }
        if (main.getPayStatus() == null || main.getPayStatus() != 1) {
            throw new BizException(400, "订单未支付，不能发货");
        }
        if (main.getStatus() == null || main.getStatus() == 5) {
            throw new BizException(400, "订单已取消");
        }
        if (main.getStatus() != 1 && main.getStatus() != 2) {
            throw new BizException(400, "当前订单状态不能发货");
        }

        OmsOrderSub locked = getSubForUpdate(subId);
        if (locked == null) {
            throw new BizException(404, "子订单不存在");
        }
        Byte st = locked.getStatus();
        if (st == null || st != 0) {
            throw new BizException(400, "当前状态不能发货（" + subStatusText(st) + "）");
        }

        int affected = baseMapper.update(null, new LambdaUpdateWrapper<OmsOrderSub>()
                .set(OmsOrderSub::getStatus, (byte) 1)
                .eq(OmsOrderSub::getId, subId)
                .eq(OmsOrderSub::getStatus, (byte) 0));
        if (affected == 0) {
            throw new BizException(400, "当前状态不能发货");
        }
        refreshMainStatus(sub.getMainId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirm(Long subId) {
        if (subId == null) {
            throw new BizException(400, "子订单 id 不能为空");
        }
        OmsOrderSub sub = getById(subId);
        if (sub == null) {
            throw new BizException(404, "子订单不存在");
        }

        // 先锁主单，再锁子单
        OmsOrderMain main = lockMain(sub.getMainId());
        if (main == null || !Objects.equals(main.getUserId(), UserContext.getUserId())) {
            throw new BizException(404, "子订单不存在");
        }
        if (main.getStatus() == null || main.getStatus() == 5) {
            throw new BizException(400, "订单已取消");
        }

        OmsOrderSub locked = getSubForUpdate(subId);
        if (locked == null) {
            throw new BizException(404, "子订单不存在");
        }
        // 未结退款（0/2/3）检查先于子单状态检查：只要存在未结退款，统一提示退款处理中
        long openRefund = refundRecordMapper.selectCount(new LambdaQueryWrapper<OmsRefundRecord>()
                .eq(OmsRefundRecord::getSubOrderNo, locked.getSubOrderNo())
                .in(OmsRefundRecord::getStatus, (byte) 0, (byte) 2, (byte) 3));
        if (openRefund > 0) {
            throw new BizException(400, "退款处理中，不能确认收货");
        }
        Byte st = locked.getStatus();
        if (st == null || st != 1) {
            throw new BizException(400, "当前状态不能确认收货（" + subStatusText(st) + "）");
        }

        int affected = baseMapper.update(null, new LambdaUpdateWrapper<OmsOrderSub>()
                .set(OmsOrderSub::getStatus, (byte) 2)
                .eq(OmsOrderSub::getId, subId)
                .eq(OmsOrderSub::getStatus, (byte) 1));
        if (affected == 0) {
            throw new BizException(400, "当前状态不能确认收货");
        }
        refreshMainStatus(sub.getMainId());
    }

    /**
     * 聚合主单状态：全部子单已收货→4；全部子单已发货（含已收货/退款中/已退款）→3；
     * 部分已发货→2；否则→1。仅更新处于 1/2/3 的主单，避免覆盖待付款/已取消/已完成。
     */
    @Override
    public void refreshMainStatus(Long mainId) {
        // 主单行已在事务内加锁，这里用锁定读取子单，保证读到其他事务已提交的最新状态
        List<OmsOrderSub> subs = list(new LambdaQueryWrapper<OmsOrderSub>()
                .eq(OmsOrderSub::getMainId, mainId)
                .orderByAsc(OmsOrderSub::getId)
                .last("FOR UPDATE"));
        if (subs.isEmpty()) {
            return;
        }
        int total = subs.size();
        int allReceived = 0;
        int shipped = 0;
        for (OmsOrderSub s : subs) {
            Byte st = s.getStatus();
            if (st == null) {
                continue;
            }
            if (st == 2) {
                allReceived++;
            }
            if (st >= 1) {
                shipped++;
            }
        }
        byte newStatus;
        if (allReceived == total) {
            newStatus = 4;
        } else if (shipped == total) {
            newStatus = 3;
        } else if (shipped > 0) {
            newStatus = 2;
        } else {
            newStatus = 1;
        }
        mainMapper.update(null, new LambdaUpdateWrapper<OmsOrderMain>()
                .set(OmsOrderMain::getStatus, newStatus)
                .eq(OmsOrderMain::getId, mainId)
                .in(OmsOrderMain::getStatus, (byte) 1, (byte) 2, (byte) 3));
    }

    private OmsOrderMain lockMain(Long mainId) {
        return mainMapper.selectOne(new LambdaQueryWrapper<OmsOrderMain>()
                .eq(OmsOrderMain::getId, mainId)
                .last("FOR UPDATE"));
    }

    private OmsOrderSub getSubForUpdate(Long subId) {
        return getOne(new LambdaQueryWrapper<OmsOrderSub>()
                .eq(OmsOrderSub::getId, subId)
                .last("FOR UPDATE"), false);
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
