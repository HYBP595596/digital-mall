package org.example.biyeshejibackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 商家入驻申请请求体：{ shopName, idCard }。
 */
@Data
public class ShopApplyDTO {

    @NotBlank(message = "店铺名称不能为空")
    @Size(max = 100, message = "店铺名称最多 100 字")
    private String shopName;

    @NotBlank(message = "身份证/营业执照号不能为空")
    @Size(max = 100, message = "身份证/营业执照号最多 100 字")
    private String idCard;
}
