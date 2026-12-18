package org.example.biyeshejibackend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 商家退款审核请求体：{ status: 1同意 2拒绝, merchantReply? }。
 * <p>
 * 拒绝时 merchantReply 必填由 Service 校验（不能加 @NotBlank 否则同意时也 400）。
 */
@Data
public class RefundAuditDTO {

    @NotNull(message = "审核状态不能为空")
    @Min(value = 1, message = "状态只能是 1 同意 或 2 拒绝")
    @Max(value = 2, message = "状态只能是 1 同意 或 2 拒绝")
    private Integer status;

    @Size(max = 255, message = "审核回复不能超过 255 字")
    private String merchantReply;
}
