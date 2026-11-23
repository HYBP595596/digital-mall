package org.example.biyeshejibackend.controller;

import org.example.biyeshejibackend.common.Result;
import org.example.biyeshejibackend.entity.PmsSpu;
import org.example.biyeshejibackend.service.PmsSpuService;
import org.example.biyeshejibackend.utils.UserContext;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 商品 SPU 接口（商家端）。
 */
@RestController
@RequestMapping("/pmsSpu")
public class PmsSpuController {

    private final PmsSpuService spuService;

    public PmsSpuController(PmsSpuService spuService) {
        this.spuService = spuService;
    }

    /**
     * 发布商品。
     * <p>
     * 当前登录用户来自 JWT（{@link UserContext#getUserId()}），
     * 真实业务应再根据 userId 查出该用户所属店铺 id 赋给 {@code shopId}；
     * 这里先留出注释，等你把 ums_shop 与 sys_user 的关联补上即可。
     */
    @PostMapping("/publish")
    public Result<?> publish(@RequestBody PmsSpu spu) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.error(401, "未登录");
        }

        // TODO 根据 userId 查店铺：spu.setShopId(shopService.getByUserId(userId).getId());
        if (spu.getShopId() == null) {
            return Result.error(400, "请先指定店铺 shopId（待接入店铺模块）");
        }

        // audit_status: 0待审 1通过 2驳回
        spu.setAuditStatus((byte) 0);
        spu.setSales(0);
        spuService.save(spu);
        return Result.success(spu);
    }
}
