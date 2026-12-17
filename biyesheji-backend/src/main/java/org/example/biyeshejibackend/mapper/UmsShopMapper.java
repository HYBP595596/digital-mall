package org.example.biyeshejibackend.mapper;

import org.example.biyeshejibackend.entity.UmsShop;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * <p>
 * 店铺表 Mapper 接口
 * </p>
 *
 * @author digital-mall
 * @since 2026-11-16
 */
@Mapper
public interface UmsShopMapper extends BaseMapper<UmsShop> {

    /**
     * 按 user_id 统计店铺数（包含逻辑删除行）。
     * <p>
     * 入驻防重专用：ums_shop.user_id 有全表唯一键 uk_user_id，
     * 逻辑删除的旧店仍占用该唯一键；普通 count 会被 @TableLogic 过滤掉导致漏判。
     */
    @Select("SELECT COUNT(*) FROM ums_shop WHERE user_id = #{userId}")
    long countByUserIdIncludeDeleted(@Param("userId") Long userId);
}
