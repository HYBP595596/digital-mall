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
     * 校验订单归属当前登录用户、主单未取消、子单已发货。
     */
    void confirm(Long subId);
}
