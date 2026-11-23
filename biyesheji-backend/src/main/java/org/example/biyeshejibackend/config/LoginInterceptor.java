package org.example.biyeshejibackend.config;

import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.biyeshejibackend.utils.JwtUtil;
import org.example.biyeshejibackend.utils.UserContext;
import org.springframework.http.HttpMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * JWT 登录拦截器。
 * <p>
 * 流程：取 Authorization 头 → 去掉 "Bearer " 前缀 → 解析校验 → 把 userId 放进 UserContext。
 * 校验失败直接返回 401，前端拦截器据此跳转登录页。
 */
public class LoginInterceptor implements HandlerInterceptor {

    private static final String HEADER = "Authorization";
    private static final String PREFIX = "Bearer ";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 预检请求直接放行，否则浏览器跨域失败
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }

        String token = request.getHeader(HEADER);
        if (token == null || token.isBlank()) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }

        try {
            if (token.startsWith(PREFIX)) {
                token = token.substring(PREFIX.length());
            }
            Claims claims = JwtUtil.parseToken(token);
            Object userId = claims.get("userId");
            if (userId == null) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return false;
            }
            UserContext.setUserId(Long.valueOf(userId.toString()));
            return true;
        } catch (Exception e) {
            // 过期、伪造、格式错误统一按未登录处理
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        // 必须清理，避免线程复用导致用户身份串号
        UserContext.clear();
    }
}
