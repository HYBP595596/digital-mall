package org.example.biyeshejibackend.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.example.biyeshejibackend.entity.OmsOrderSub;

import java.util.List;

/**
 * 子订单服务：商家发货、买家确认收货，以及按主单查询子单。
 */
public interface OmsOrderSubService extends IService<OmsOrderSub> {

    /** 按主单 id 查询子单（普通读，供其他服务复用） */
    List<OmsOrderSub> listByMainId(Long mainId);

    /**
     * 商家发货：子单 0→1，聚合主单状态。
     * 校验本店归属、主单已支付且未取消、子单待发货。
     */
    void ship(Long subId);

    /**
     * 买家确认收货：子单 1→2，聚合主单状态。
     * 校验订单归属当前登录用户、主单未取消、无未结退款、子单已发货。
     */
    void confirm(Long subId);

    /**
     * 按子单状态聚合主单状态（发货/确认收货/退款申请/审核/裁决/关闭共用）。
     * <p>
     * 调用方须在事务内并已锁定主单行；本方法内部对子单使用 {@code FOR UPDATE} 锁定读取，
     * 保证读到其他事务已提交的最新状态。仅更新处于 1/2/3 的主单，避免覆盖待付款/已取消/已完成。
     */
    void refreshMainStatus(Long mainId);
}
