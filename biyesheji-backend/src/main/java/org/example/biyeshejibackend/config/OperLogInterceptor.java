package org.example.biyeshejibackend.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.example.biyeshejibackend.common.annotation.Log;
import org.example.biyeshejibackend.entity.SysOperLog;
import org.example.biyeshejibackend.service.SysOperLogService;
import org.example.biyeshejibackend.utils.UserContext;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.LocalDateTime;

/**
 * 操作日志拦截器（替代 AspectJ 切面：无需 aspectjweaver 依赖，可离线构建）。
 * <p>
 * 注册在 {@link LoginInterceptor} 之后：
 * <ul>
 *   <li>LoginInterceptor 返回 false（401/403）时本拦截器不会进入，天然不记日志；</li>
 *   <li>afterCompletion 按注册逆序执行 → 本拦截器先于 LoginInterceptor.afterCompletion 运行，
 *       此时 {@link UserContext} 尚未清空，能取到当前用户名。</li>
 * </ul>
 * 失败判定：业务异常（BizException 等）被 {@code GlobalExceptionHandler} 处理后，Spring MVC 传进来的
 * {@code ex} 可能为 null，因此异常处理器会额外往请求属性写失败标记（{@link #OPER_LOG_FAILED_ATTR}），
 * 本拦截器两者取或，失败时标题追加 {@code [失败]}。
 * <p>
 * 已知取舍：不记录请求参数（避免密码/身份证等敏感信息落日志）；写日志失败吞掉异常，不影响业务。
 */
@Slf4j
public class OperLogInterceptor implements HandlerInterceptor {

    /** 请求属性：GlobalExceptionHandler 处理异常后写入，表示本次请求业务失败 */
    public static final String OPER_LOG_FAILED_ATTR = "digitalMall.operLogFailed";

    private final SysOperLogService sysOperLogService;

    public OperLogInterceptor(SysOperLogService sysOperLogService) {
        this.sysOperLogService = sysOperLogService;
    }

    @Override
    public void afterCompletion(HttpServletRequest req, HttpServletResponse resp,
                                Object handler, Exception ex) {
        if (!(handler instanceof HandlerMethod hm)) {
            return;
        }
        Log logAnno = hm.getMethodAnnotation(Log.class);
        if (logAnno == null) {
            return;
        }

        try {
            boolean failed = ex != null
                    || Boolean.TRUE.equals(req.getAttribute(OPER_LOG_FAILED_ATTR));

            SysOperLog operLogEntity = new SysOperLog();
            String title = logAnno.title();
            if (failed) {
                title = title + "[失败]";
            }
            operLogEntity.setTitle(title);
            operLogEntity.setBusinessType(logAnno.businessType());
            operLogEntity.setMethod(hm.getBeanType().getSimpleName() + "." + hm.getMethod().getName());
            operLogEntity.setRequestMethod(req.getMethod());
            operLogEntity.setOperUrl(req.getRequestURI());
            operLogEntity.setOperIp(getIp(req));
            operLogEntity.setOperTime(LocalDateTime.now());

            String username = UserContext.getUsername();
            operLogEntity.setOperName(username != null && !username.isBlank() ? username : "匿名");

            sysOperLogService.save(operLogEntity);
        } catch (Exception e) {
            log.error("操作日志写入失败", e);   // 吞掉，不影响业务
        }
    }

    private String getIp(HttpServletRequest req) {
        String ip = req.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank()) {
            ip = req.getRemoteAddr();
        }
        // 多级代理时取第一段
        int comma = ip.indexOf(',');
        if (comma > 0) {
            ip = ip.substring(0, comma).trim();
        }
        return ip == null ? "" : ip;
    }
}
