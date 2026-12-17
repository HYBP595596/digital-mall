package org.example.biyeshejibackend.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import org.example.biyeshejibackend.dto.OrderDetailVO;
import org.example.biyeshejibackend.dto.OrderPayDTO;
import org.example.biyeshejibackend.dto.OrderPayVO;
import org.example.biyeshejibackend.dto.OrderSubmitDTO;
import org.example.biyeshejibackend.dto.OrderSubmitVO;
import org.example.biyeshejibackend.entity.OmsOrderMain;

/**
 * <p>
 * 主订单表 服务类
 * </p>
 *
 * @author digital-mall
 * @since 2026-11-16
 */
public interface OmsOrderMainService extends IService<OmsOrderMain> {

    /** 整车下单：按店铺拆子订单 + 条件扣库存（任一失败整体回滚）+ 清空购物车 */
    OrderSubmitVO submit(Long userId, OrderSubmitDTO dto);

    /** 模拟支付：仅成功路径（写成功流水 + 主单转待发货）；重复支付/已取消报错 */
    OrderPayVO pay(Long userId, OrderPayDTO dto);

    /** 我的订单分页（轻量，仅主订单） */
    IPage<OmsOrderMain> myPage(Long userId, long current, long size);

    /** 订单详情：本人订单 + 子订单 + 明细（非本人统一 404） */
    OrderDetailVO detail(Long userId, String orderNo);

    /**
     * 管理端订单详情（ADMIN / MERCHANT）。
     * ADMIN：任意订单 + 全部子单/明细；MERCHANT：仅含本店子单的订单，且只返回本店子单/明细（无本店子单 → 404）。
     */
    OrderDetailVO adminDetail(String orderNo);

    /** 取消未支付订单：条件更新 + 回补库存 */
    void cancel(Long userId, String orderNo);

    /** 管理端订单分页（ADMIN 全部；MERCHANT 仅含本店子单的订单） */
    IPage<OmsOrderMain> adminPage(long current, long size, Byte status);
}
