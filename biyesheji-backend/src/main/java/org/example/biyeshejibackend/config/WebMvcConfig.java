package org.example.biyeshejibackend.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.example.biyeshejibackend.service.SysOperLogService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web 统一配置：跨域 + 登录拦截器 + 操作日志拦截器 + Knife4j 文档信息。
 * <p>
 * 说明：原来的 {@code CorsConfig} 已合并到本类，避免两个 WebMvcConfigurer 重复注册跨域映射。
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    /** 无需登录即可访问的路径 */
    private static final String[] EXCLUDE_PATHS = {
            "/sysUser/login",
            "/sysUser/register",
            "/db/health",          // 原 /db/** 收紧为精确路径，避免以后新增 /db/xxx 被自动放行
            "/error",
            "/doc.html",
            "/webjars/**",
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-resources/**"
    };

    private final SysOperLogService sysOperLogService;

    public WebMvcConfig(SysOperLogService sysOperLogService) {
        this.sysOperLogService = sysOperLogService;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // 开发期前端走 Vite 代理（同源），本来就不需要 CORS；
        // 这里只为"前端直连后端"的场景放行本机来源，不要写成 "*"。
        registry.addMapping("/**")
                .allowedOriginPatterns(
                        "http://localhost:*",
                        "http://127.0.0.1:*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new LoginInterceptor())
                .addPathPatterns("/**")
                .excludePathPatterns(EXCLUDE_PATHS);

        // 操作日志拦截器必须注册在 LoginInterceptor 之后：
        // LoginInterceptor 返回 false（401/403）时本拦截器不执行，天然不记日志；
        // afterCompletion 按逆序执行，本拦截器先于 LoginInterceptor 清理 UserContext。
        registry.addInterceptor(new OperLogInterceptor(sysOperLogService))
                .addPathPatterns("/**")
                .excludePathPatterns(EXCLUDE_PATHS);
    }

    /** Knife4j / Swagger 文档信息 */
    @Bean
    public OpenAPI springShopOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("数字商城 API")
                .description("digital_mall 毕业设计接口文档")
                .version("v1.0"));
    }
}
