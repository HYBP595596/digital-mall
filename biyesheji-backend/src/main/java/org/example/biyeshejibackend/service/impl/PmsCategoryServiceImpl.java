package org.example.biyeshejibackend.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.example.biyeshejibackend.entity.PmsCategory;
import org.example.biyeshejibackend.mapper.PmsCategoryMapper;
import org.example.biyeshejibackend.service.PmsCategoryService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 商品分类业务实现。
 */
@Service
public class PmsCategoryServiceImpl extends ServiceImpl<PmsCategoryMapper, PmsCategory>
        implements PmsCategoryService {

    @Override
    public List<PmsCategory> listAll() {
        return lambdaQuery()
                .orderByAsc(PmsCategory::getSort)
                .orderByAsc(PmsCategory::getId)
                .list();
    }
}
