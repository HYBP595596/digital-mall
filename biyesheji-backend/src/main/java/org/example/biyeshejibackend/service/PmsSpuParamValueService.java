package org.example.biyeshejibackend.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.example.biyeshejibackend.entity.PmsSpuParamValue;
import org.example.biyeshejibackend.dto.SpuParamValueVO;

import java.util.List;

/**
 * 商品参数值表 服务类。
 */
public interface PmsSpuParamValueService extends IService<PmsSpuParamValue> {

    /** 按 SPU 查参数值，附带 paramItem.name（详情页展示用） */
    List<SpuParamValueVO> listBySpuIdWithName(Long spuId);
}
