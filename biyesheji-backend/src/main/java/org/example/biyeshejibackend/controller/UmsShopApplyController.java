package org.example.biyeshejibackend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import jakarta.validation.Valid;
import org.example.biyeshejibackend.common.RequireRole;
import org.example.biyeshejibackend.common.Result;
import org.example.biyeshejibackend.common.annotation.Log;
import org.example.biyeshejibackend.dto.ShopApplyDTO;
import org.example.biyeshejibackend.dto.ShopAuditDTO;
import org.example.biyeshejibackend.entity.UmsShopApply;
import org.example.biyeshejibackend.service.UmsShopApplyService;
import org.example.biyeshejibackend.utils.UserContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 商家入驻申请接口。
 * <p>
 * 规范例外：{@code POST /apply}、{@code GET /my} 面向「任意登录用户」，不加 {@code @RequireRole}；
 * 管理端 {@code GET /admin/page}、{@code POST /audit/{id}} 走 {@code @RequireRole({"ADMIN"})}。
 * 全部不在匿名白名单中（未登录 401）。
 */
@RestController
@RequestMapping("/umsShopApply")
public class UmsShopApplyController {

    private final UmsShopApplyService umsShopApplyService;

    public UmsShopApplyController(UmsShopApplyService umsShopApplyService) {
        this.umsShopApplyService = umsShopApplyService;
    }

    /** 提交入驻申请（任意登录用户） */
    @PostMapping("/apply")
    @Log(title = "提交入驻申请", businessType = 1)
    public Result<UmsShopApply> apply(@Valid @RequestBody ShopApplyDTO dto) {
        return Result.success(umsShopApplyService.apply(UserContext.getUserId(), dto));
    }

    /** 我的申请记录（任意登录用户） */
    @GetMapping("/my")
    public Result<List<UmsShopApply>> my() {
        return Result.success(umsShopApplyService.my(UserContext.getUserId()));
    }

    /** 管理端入驻申请分页（仅 ADMIN，可选 status 过滤） */
    @RequireRole({"ADMIN"})
    @GetMapping("/admin/page")
    public Result<IPage<UmsShopApply>> adminPage(@RequestParam(defaultValue = "1") long current,
                                                 @RequestParam(defaultValue = "10") long size,
                                                 @RequestParam(required = false) Byte status) {
        return Result.success(umsShopApplyService.adminPage(current, size, status));
    }

    /** 入驻审核（仅 ADMIN）：status=1 通过 / 2 驳回（驳回必须 remark） */
    @RequireRole({"ADMIN"})
    @PostMapping("/audit/{id}")
    @Log(title = "商家入驻审核", businessType = 4)
    public Result<?> audit(@PathVariable Long id, @Valid @RequestBody ShopAuditDTO dto) {
        umsShopApplyService.audit(id, dto);
        return Result.success();
    }
}
