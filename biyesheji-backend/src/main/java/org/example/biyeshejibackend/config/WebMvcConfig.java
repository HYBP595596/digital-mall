package org.example.biyeshejibackend.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.example.biyeshejibackend.service.SysOperLogService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Web 统一配置：跨域 + 登录拦截器 + 操作日志拦截器 + 上传静态资源映射 + Knife4j 文档信息。
 * <p>
 * 说明：原来的 {@code CorsConfig} 已合并到本类，避免两个 WebMvcConfigurer 重复注册跨域映射。
 */
@Slf4j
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
            "/swagger-resources/**",
            "/uploads/**"          // 上传静态资源：浏览器 <img> 不带 token，必须免登录
    };

    private final SysOperLogService sysOperLogService;
    private final String uploadDir;

    public WebMvcConfig(SysOperLogService sysOperLogService,
                        @Value("${file.upload-dir:./uploads}") String uploadDir) {
        this.sysOperLogService = sysOperLogService;
        this.uploadDir = uploadDir;
    }

    /** 启动时创建上传目录并打印绝对路径（方便核对落点） */
    @PostConstruct
    public void initUploadDir() {
        try {
            Path root = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(root);
            log.info("上传目录: {}", root);
        } catch (IOException e) {
            throw new IllegalStateException("无法创建上传目录: " + uploadDir, e);
        }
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
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // /uploads/** → ${file.upload-dir} 本地目录
        Path root = Paths.get(uploadDir).toAbsolutePath().normalize();
        String location = root.toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(location);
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
