package org.example.biyeshejibackend.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.example.biyeshejibackend.entity.PmsSpuTag;
import org.example.biyeshejibackend.mapper.PmsSpuTagMapper;
import org.example.biyeshejibackend.service.PmsSpuTagService;
import org.springframework.stereotype.Service;

/**
 * 商品-标签关联服务实现。
 */
@Service
public class PmsSpuTagServiceImpl extends ServiceImpl<PmsSpuTagMapper, PmsSpuTag>
        implements PmsSpuTagService {
}
