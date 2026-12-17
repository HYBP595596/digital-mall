package org.example.biyeshejibackend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import jakarta.validation.Valid;
import org.example.biyeshejibackend.common.RequireRole;
import org.example.biyeshejibackend.common.Result;
import org.example.biyeshejibackend.common.annotation.Log;
import org.example.biyeshejibackend.dto.OrderDetailVO;
import org.example.biyeshejibackend.dto.OrderPayDTO;
import org.example.biyeshejibackend.dto.OrderPayVO;
import org.example.biyeshejibackend.dto.OrderSubmitDTO;
import org.example.biyeshejibackend.dto.OrderSubmitVO;
import org.example.biyeshejibackend.entity.OmsOrderMain;
import org.example.biyeshejibackend.service.OmsOrderMainService;
import org.example.biyeshejibackend.utils.UserContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 主订单接口：下单 / 模拟支付 / 我的订单 / 详情 / 取消。
 * <p>
 * 规范例外：以上 5 个接口面向「任意登录用户」，不加 {@code @RequireRole}；
 * 但都不在匿名白名单中，未登录返回 401；按订单号的操作在 Service 层校验订单归属（非本人 404）。
 * 管理端分页 {@code GET /admin/page} 走 {@code @RequireRole({"ADMIN","MERCHANT"})}，不在白名单。
 */
@RestController
@RequestMapping("/omsOrderMain")
public class OmsOrderMainController {

    private final OmsOrderMainService omsOrderMainService;

    public OmsOrderMainController(OmsOrderMainService omsOrderMainService) {
        this.omsOrderMainService = omsOrderMainService;
    }

    /** 提交订单：整车下单（body: {addressId, remark}） */
    @PostMapping("/submit")
    @Log(title = "提交订单", businessType = 1)
    public Result<OrderSubmitVO> submit(@Valid @RequestBody OrderSubmitDTO dto) {
        return Result.success(omsOrderMainService.submit(UserContext.getUserId(), dto));
    }

    /** 模拟支付（body: {orderNo, payMethod?}） */
    @PostMapping("/pay")
    @Log(title = "模拟支付", businessType = 7)
    public Result<OrderPayVO> pay(@Valid @RequestBody OrderPayDTO dto) {
        return Result.success(omsOrderMainService.pay(UserContext.getUserId(), dto));
    }

    /** 我的订单分页（轻量，仅主订单） */
    @GetMapping("/my")
    public Result<IPage<OmsOrderMain>> my(@RequestParam(defaultValue = "1") long current,
                                          @RequestParam(defaultValue = "10") long size) {
        return Result.success(omsOrderMainService.myPage(UserContext.getUserId(), current, size));
    }

    /** 订单详情（含子订单 + 明细；仅本人可看） */
    @GetMapping("/{orderNo}")
    public Result<OrderDetailVO> detail(@PathVariable String orderNo) {
        return Result.success(omsOrderMainService.detail(UserContext.getUserId(), orderNo));
    }

    /** 取消未支付订单（回补库存） */
    @PostMapping("/cancel/{orderNo}")
    @Log(title = "取消订单", businessType = 2)
    public Result<?> cancel(@PathVariable String orderNo) {
        omsOrderMainService.cancel(UserContext.getUserId(), orderNo);
        return Result.success();
    }

    /** 管理端订单分页（ADMIN 全部；MERCHANT 仅含本店子单的订单） */
    @RequireRole({"ADMIN", "MERCHANT"})
    @GetMapping("/admin/page")
    public Result<IPage<OmsOrderMain>> adminPage(@RequestParam(defaultValue = "1") long current,
                                                 @RequestParam(defaultValue = "10") long size,
                                                 @RequestParam(required = false) Byte status) {
        return Result.success(omsOrderMainService.adminPage(current, size, status));
    }

    /**
     * 管理端订单详情（ADMIN / MERCHANT）：ADMIN 全部子单/明细；
     * MERCHANT 仅含本店子单的订单且只返回本店子单/明细（无本店子单 → 404）。
     */
    @RequireRole({"ADMIN", "MERCHANT"})
    @GetMapping("/admin/{orderNo}")
    public Result<OrderDetailVO> adminDetail(@PathVariable String orderNo) {
        return Result.success(omsOrderMainService.adminDetail(orderNo));
    }
}
