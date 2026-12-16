package org.example.biyeshejibackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.example.biyeshejibackend.entity.PmsSpuTag;

/**
 * 商品-标签关联 Mapper。
 */
@Mapper
public interface PmsSpuTagMapper extends BaseMapper<PmsSpuTag> {
}
