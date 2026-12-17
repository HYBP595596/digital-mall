package org.example.biyeshejibackend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 商品审核请求体：{ auditStatus, auditReason }。
 * <p>
 * auditStatus：1 通过 / 2 驳回（驳回时 auditReason 必填由 Service 校验）。
 */
@Data
public class SpuAuditDTO {

    @NotNull(message = "审核状态不能为空")
    @Min(value = 1, message = "状态只能是 1 通过 或 2 驳回")
    @Max(value = 2, message = "状态只能是 1 通过 或 2 驳回")
    private Integer auditStatus;

    @Size(max = 255, message = "原因不能超过 255 字")
    private String auditReason;
}
