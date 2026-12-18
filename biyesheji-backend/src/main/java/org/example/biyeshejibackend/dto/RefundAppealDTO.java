package org.example.biyeshejibackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 退款申诉请求体：{ appealReason }（商家拒绝后买家申请平台介入）。
 */
@Data
public class RefundAppealDTO {

    @NotBlank(message = "申诉理由不能为空")
    @Size(max = 255, message = "申诉理由不能超过 255 字")
    private String appealReason;
}
