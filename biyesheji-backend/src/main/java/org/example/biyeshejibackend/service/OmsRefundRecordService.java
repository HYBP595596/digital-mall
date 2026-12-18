package org.example.biyeshejibackend.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import org.example.biyeshejibackend.dto.RefundAppealDTO;
import org.example.biyeshejibackend.dto.RefundApplyDTO;
import org.example.biyeshejibackend.dto.RefundAuditDTO;
import org.example.biyeshejibackend.dto.RefundPlatformDTO;
import org.example.biyeshejibackend.dto.RefundRecordVO;
import org.example.biyeshejibackend.entity.OmsRefundRecord;

/**
 * 退款记录服务（P1-8 多方协商）：
 * 买家申请(0) → 商家审核(同意1 / 拒绝2) → 买家可关闭(6)或申诉(3) → 平台裁决(同意4 / 拒绝5)；6=已关闭。
 * <p>
 * 加锁顺序统一为「主单行 FOR UPDATE → 子单行 FOR UPDATE」；所有写操作条件更新 + 事务。
 */
public interface OmsRefundRecordService extends IService<OmsRefundRecord> {

    /** 买家对子单申请退款：子单 1/2 → 3，记录 status=0，记 prev_sub_status */
    void apply(RefundApplyDTO dto);

    /** 买家关闭退款申请：status ∈ {0,2} → 6；撤销(0)回退子单，接受商家拒绝(2)子单不动 */
    void close(Long id);

    /** 买家申诉（商家拒绝后申请平台介入）：status 2 → 3，刷新 prev_sub_status=当前子单状态，子单 1/2 → 3 */
    void appeal(Long id, RefundAppealDTO dto);

    /** 商家审核（仅本店子单）：status 0 → 1(同意，子单→4，主单累加退款额) 或 2(拒绝，子单回退 prev_sub_status) */
    void audit(Long id, RefundAuditDTO dto);

    /** 平台裁决（ADMIN）：status 3 → 4(同意，子单→4，主单累加退款额) 或 5(拒绝，子单回退 prev_sub_status) */
    void platform(Long id, RefundPlatformDTO dto);

    /** 我的退款记录分页（当前登录用户，按 id 倒序） */
    IPage<RefundRecordVO> myPage(long current, long size);

    /** 管理端退款分页（ADMIN 全部；MERCHANT 仅本店子单；status 可选过滤；按 id 倒序） */
    IPage<RefundRecordVO> adminPage(long current, long size, Byte status);
}
