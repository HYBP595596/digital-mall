package org.example.biyeshejibackend.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.example.biyeshejibackend.entity.PmsSpuParamValue;
import org.example.biyeshejibackend.entity.PmsTag;

import java.util.List;

/**
 * 全局标签服务。
 */
public interface PmsTagService extends IService<PmsTag> {

    /**
     * 给某 SPU 同步标签（参数值 + 特点标签）。
     * <p>
     * 先清掉该 SPU 的旧关联，再按参数值与特点标签重新建立关联（标签本身不删除）。
     *
     * @param spuId        商品 id
     * @param paramValues  SPU 的参数值列表（可为空）
     * @param featureTags  商家自由填的特点标签（可为空）
     */
    void syncSpuTags(Long spuId, List<PmsSpuParamValue> paramValues, List<String> featureTags);

    /** 按关键词模糊搜标签（自动补全用） */
    List<PmsTag> search(String keyword, int limit);
}
