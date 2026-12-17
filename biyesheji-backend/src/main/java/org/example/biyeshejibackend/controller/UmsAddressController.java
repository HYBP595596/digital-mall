package org.example.biyeshejibackend.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.example.biyeshejibackend.common.Result;
import org.example.biyeshejibackend.entity.UmsAddress;
import org.example.biyeshejibackend.service.UmsAddressService;
import org.example.biyeshejibackend.utils.UserContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 收货地址接口。
 * <p>
 * 规范例外：{@code GET /umsAddress/my} 面向「任意登录用户」，不加 {@code @RequireRole}；
 * 也不在匿名白名单中（未登录 401）。地址新增/编辑/删除留 P5 补。
 */
@RestController
@RequestMapping("/umsAddress")
public class UmsAddressController {

    private final UmsAddressService umsAddressService;

    public UmsAddressController(UmsAddressService umsAddressService) {
        this.umsAddressService = umsAddressService;
    }

    /** 我的收货地址（默认地址在前，其次新地址在前） */
    @GetMapping("/my")
    public Result<List<UmsAddress>> my() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        return Result.success(umsAddressService.list(new LambdaQueryWrapper<UmsAddress>()
                .eq(UmsAddress::getUserId, userId)
                .orderByDesc(UmsAddress::getIsDefault)
                .orderByDesc(UmsAddress::getId)));
    }
}
