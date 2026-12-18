package org.example.biyeshejibackend.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import jakarta.validation.Valid;
import org.example.biyeshejibackend.common.RequireRole;
import org.example.biyeshejibackend.common.Result;
import org.example.biyeshejibackend.common.annotation.Log;
import org.example.biyeshejibackend.dto.RefundAppealDTO;
import org.example.biyeshejibackend.dto.RefundApplyDTO;
import org.example.biyeshejibackend.dto.RefundAuditDTO;
import org.example.biyeshejibackend.dto.RefundPlatformDTO;
import org.example.biyeshejibackend.dto.RefundRecordVO;
import org.example.biyeshejibackend.service.OmsRefundRecordService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 退款记录接口（P1-8 多方协商）：买家申请/关闭/申诉/我的退款，商家审核，平台裁决，管理端列表。
 * <p>
 * 权限说明：
 * <ul>
 *   <li>规范例外：apply / close / appeal / my 面向「任意登录用户」，不加 {@code @RequireRole}，
 *       但均不在匿名白名单；按 id 操作在 Service 层校验归属（非本人统一 404）。</li>
 *   <li>audit 仅 MERCHANT（ADMIN 403）；platform 仅 ADMIN；admin/page 为 ADMIN, MERCHANT。</li>
 *   <li>平台拒绝（status=5）为系统终态，后续申诉走人工客服，不在系统范围。</li>
 * </ul>
 */
@RestController
@RequestMapping("/omsRefundRecord")
public class OmsRefundRecordController {

    private final OmsRefundRecordService omsRefundRecordService;

    public OmsRefundRecordController(OmsRefundRecordService omsRefundRecordService) {
        this.omsRefundRecordService = omsRefundRecordService;
    }

    /** 买家对子单申请退款（body: {subId, reason}） */
    @PostMapping("/apply")
    @Log(title = "申请退款", businessType = 1)
    public Result<?> apply(@Valid @RequestBody RefundApplyDTO dto) {
        omsRefundRecordService.apply(dto);
        return Result.success();
    }

    /** 买家关闭退款：撤销待审核(0→6，子单回退) / 接受商家拒绝(2→6，子单不动) */
    @PostMapping("/close/{id}")
    @Log(title = "关闭退款", businessType = 2)
    public Result<?> close(@PathVariable Long id) {
        omsRefundRecordService.close(id);
        return Result.success();
    }

    /** 买家申诉（商家拒绝后申请平台介入；body: {appealReason}） */
    @PostMapping("/appeal/{id}")
    @Log(title = "退款申诉", businessType = 2)
    public Result<?> appeal(@PathVariable Long id, @Valid @RequestBody RefundAppealDTO dto) {
        omsRefundRecordService.appeal(id, dto);
        return Result.success();
    }

    /** 商家退款审核（仅 MERCHANT；body: {status: 1同意 2拒绝, merchantReply?}） */
    @PostMapping("/audit/{id}")
    @RequireRole({"MERCHANT"})
    @Log(title = "商家退款审核", businessType = 4)
    public Result<?> audit(@PathVariable Long id, @Valid @RequestBody RefundAuditDTO dto) {
        omsRefundRecordService.audit(id, dto);
        return Result.success();
    }

    /** 平台退款裁决（仅 ADMIN；body: {status: 4同意 5拒绝, adminReply?}） */
    @PostMapping("/platform/{id}")
    @RequireRole({"ADMIN"})
    @Log(title = "平台退款裁决", businessType = 4)
    public Result<?> platform(@PathVariable Long id, @Valid @RequestBody RefundPlatformDTO dto) {
        omsRefundRecordService.platform(id, dto);
        return Result.success();
    }

    /** 我的退款记录分页 */
    @GetMapping("/my")
    public Result<IPage<RefundRecordVO>> my(@RequestParam(defaultValue = "1") long current,
                                            @RequestParam(defaultValue = "10") long size) {
        return Result.success(omsRefundRecordService.myPage(current, size));
    }

    /** 管理端退款分页（ADMIN 全部；MERCHANT 仅本店；status 可选过滤） */
    @RequireRole({"ADMIN", "MERCHANT"})
    @GetMapping("/admin/page")
    public Result<IPage<RefundRecordVO>> adminPage(@RequestParam(defaultValue = "1") long current,
                                                   @RequestParam(defaultValue = "10") long size,
                                                   @RequestParam(required = false) Byte status) {
        return Result.success(omsRefundRecordService.adminPage(current, size, status));
    }
}
