package org.example.biyeshejibackend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 入驻审核请求体：{ status, remark }。
 * <p>
 * status：1 通过 / 2 驳回（驳回时 remark 必填由 Service 校验，不能加 @NotBlank 否则通过时也 400）。
 */
@Data
public class ShopAuditDTO {

    @NotNull(message = "审核状态不能为空")
    @Min(value = 1, message = "状态只能是 1 通过 或 2 驳回")
    @Max(value = 2, message = "状态只能是 1 通过 或 2 驳回")
    private Integer status;

    @Size(max = 255, message = "原因不能超过 255 字")
    private String remark;
}
