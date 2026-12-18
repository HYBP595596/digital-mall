package org.example.biyeshejibackend.controller;

import org.example.biyeshejibackend.common.RequireRole;
import org.example.biyeshejibackend.common.Result;
import org.example.biyeshejibackend.common.annotation.Log;
import org.example.biyeshejibackend.service.OmsOrderSubService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 子订单接口：商家发货（MERCHANT）与买家确认收货（任意登录，校验归属）。
 * 登录拦截器已保证进入本控制器时已登录。
 */
@RestController
@RequestMapping("/omsOrderSub")
public class OmsOrderSubController {

    private final OmsOrderSubService omsOrderSubService;

    public OmsOrderSubController(OmsOrderSubService omsOrderSubService) {
        this.omsOrderSubService = omsOrderSubService;
    }

    /** 商家发货：子单 0→1，聚合主单状态；只能发本店子单 */
    @PostMapping("/ship/{subId}")
    @RequireRole({"MERCHANT"})
    @Log(title = "商家发货", businessType = 2)
    public Result<?> ship(@PathVariable Long subId) {
        omsOrderSubService.ship(subId);
        return Result.success();
    }

    /** 买家确认收货：子单 1→2，聚合主单状态；仅订单所属买家可操作 */
    @PostMapping("/confirm/{subId}")
    @Log(title = "确认收货", businessType = 2)
    public Result<?> confirm(@PathVariable Long subId) {
        omsOrderSubService.confirm(subId);
        return Result.success();
    }
}
