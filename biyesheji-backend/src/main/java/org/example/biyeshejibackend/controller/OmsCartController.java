package org.example.biyeshejibackend.controller;

import jakarta.validation.Valid;
import org.example.biyeshejibackend.common.Result;
import org.example.biyeshejibackend.dto.CartAddDTO;
import org.example.biyeshejibackend.dto.CartAddResult;
import org.example.biyeshejibackend.dto.CartShopGroup;
import org.example.biyeshejibackend.dto.CartUpdateDTO;
import org.example.biyeshejibackend.service.OmsCartService;
import org.example.biyeshejibackend.utils.UserContext;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 购物车接口（任意登录用户可用）。
 * <p>
 * 规范例外：本类 5 个接口面向「任意登录用户」，不加 {@code @RequireRole}；
 * 拦截器默认「无注解 = 只需登录」。5 个接口均不在匿名白名单中，未登录返回 401。
 * userId 一律从 JWT（UserContext）取，不信任前端；所有按 id 的操作校验归属（水平越权）。
 */
@RestController
@RequestMapping("/omsCart")
public class OmsCartController {

    private final OmsCartService omsCartService;

    public OmsCartController(OmsCartService omsCartService) {
        this.omsCartService = omsCartService;
    }

    /** 加购：{skuId, quantity}；同 user+sku 累加，超库存封顶（返回 adjusted/quantity） */
    @PostMapping
    public Result<CartAddResult> add(@Valid @RequestBody CartAddDTO dto) {
        return Result.success(omsCartService.add(UserContext.getUserId(), dto));
    }

    /** 我的购物车列表（按店铺分组） */
    @GetMapping
    public Result<List<CartShopGroup>> list() {
        return Result.success(omsCartService.list(UserContext.getUserId()));
    }

    /** 改数量 */
    @PutMapping("/{id}")
    public Result<?> update(@PathVariable Long id, @Valid @RequestBody CartUpdateDTO dto) {
        omsCartService.updateQuantity(UserContext.getUserId(), id, dto.getQuantity());
        return Result.success();
    }

    /** 删单项（逻辑删除） */
    @DeleteMapping("/{id}")
    public Result<?> remove(@PathVariable Long id) {
        omsCartService.remove(UserContext.getUserId(), id);
        return Result.success();
    }

    /** 清空我的购物车（逻辑删除） */
    @DeleteMapping
    public Result<?> clear() {
        omsCartService.clear(UserContext.getUserId());
        return Result.success();
    }
}
