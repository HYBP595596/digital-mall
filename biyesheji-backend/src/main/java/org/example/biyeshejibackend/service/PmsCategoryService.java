package org.example.biyeshejibackend.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.example.biyeshejibackend.entity.PmsCategory;

import java.util.List;

/**
 * 商品分类业务接口。
 */
public interface PmsCategoryService extends IService<PmsCategory> {

    /** 按 sort 升序查询全部未删除分类 */
    List<PmsCategory> listAll();
}
