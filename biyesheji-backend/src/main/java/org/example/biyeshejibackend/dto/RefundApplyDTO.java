package org.example.biyeshejibackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 退款申请请求体：{ subId, reason }。
 */
@Data
public class RefundApplyDTO {

    @NotNull(message = "子订单 id 不能为空")
    private Long subId;

    @NotBlank(message = "退款原因不能为空")
    @Size(max = 255, message = "退款原因不能超过 255 字")
    private String reason;
}
