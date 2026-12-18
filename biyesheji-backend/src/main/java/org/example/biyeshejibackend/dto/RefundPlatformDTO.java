package org.example.biyeshejibackend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 平台退款裁决请求体：{ status: 4同意 5拒绝, adminReply? }。
 * <p>
 * 拒绝（5）时 adminReply 必填由 Service 校验（不能加 @NotBlank 否则同意时也 400）。
 */
@Data
public class RefundPlatformDTO {

    @NotNull(message = "裁决状态不能为空")
    @Min(value = 4, message = "状态只能是 4 同意 或 5 拒绝")
    @Max(value = 5, message = "状态只能是 4 同意 或 5 拒绝")
    private Integer status;

    @Size(max = 255, message = "裁决回复不能超过 255 字")
    private String adminReply;
}
