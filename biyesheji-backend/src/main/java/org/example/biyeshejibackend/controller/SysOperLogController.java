package org.example.biyeshejibackend.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.example.biyeshejibackend.common.RequireRole;
import org.example.biyeshejibackend.common.Result;
import org.example.biyeshejibackend.entity.SysOperLog;
import org.example.biyeshejibackend.service.SysOperLogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 操作日志接口（仅 ADMIN；不在匿名白名单）。
 */
@RestController
@RequestMapping("/sysOperLog")
public class SysOperLogController {

    private final SysOperLogService sysOperLogService;

    public SysOperLogController(SysOperLogService sysOperLogService) {
        this.sysOperLogService = sysOperLogService;
    }

    /** 操作日志分页：按 oper_time 倒序、id 倒序；支持 title / operName 模糊过滤 */
    @GetMapping("/page")
    @RequireRole({"ADMIN"})
    public Result<IPage<SysOperLog>> page(@RequestParam(defaultValue = "1") long current,
                                          @RequestParam(defaultValue = "10") long size,
                                          @RequestParam(required = false) String title,
                                          @RequestParam(required = false) String operName) {
        LambdaQueryWrapper<SysOperLog> w = new LambdaQueryWrapper<>();
        if (title != null && !title.isBlank()) {
            w.like(SysOperLog::getTitle, title);
        }
        if (operName != null && !operName.isBlank()) {
            w.like(SysOperLog::getOperName, operName);
        }
        w.orderByDesc(SysOperLog::getOperTime).orderByDesc(SysOperLog::getId);
        return Result.success(sysOperLogService.page(new Page<>(current, size), w));
    }
}
