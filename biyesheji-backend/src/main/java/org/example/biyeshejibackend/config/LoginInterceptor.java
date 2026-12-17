package org.example.biyeshejibackend.config;

import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.biyeshejibackend.common.RequireRole;
import org.example.biyeshejibackend.utils.JwtUtil;
import org.example.biyeshejibackend.utils.UserContext;
import org.springframework.http.HttpMethod;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * 登录 + 角色 拦截器。
 * <p>
 * 处理顺序（<b>先认证、后判角色</b>）：
 * <ol>
 *   <li>OPTIONS 预检直接放行；</li>
 *   <li>匿名可读白名单：仅 GET 且命中 {@link #PUBLIC_GET_PATTERNS} 的请求，不校验 token 直接放行；</li>
 *   <li>取 Authorization 头，解析 JWT，把 userId + role 放进 {@link UserContext}；</li>
 *   <li>若 handler 是 Controller 方法且带 {@link RequireRole}，校验角色；不满足返回 403。</li>
 * </ol>
 * 无 @RequireRole 注解的接口 = 只需登录，任意角色可访问。
 */
public class LoginInterceptor implements HandlerInterceptor {

    private static final String HEADER = "Authorization";
    private static final String PREFIX = "Bearer ";

    /**
     * 允许匿名访问的只读接口（仅 GET）。
     * 说明：AntPathMatcher 无状态，遍历 List 时先命中先 return；
     * 此处把精确路径写在 {id} 前面，是「精确 → 通配」的可读性习惯，并避免未来
     * 按 pattern 做差异化权限时产生歧义（当前所有匹配均返回 true）。
     */
    private static final List<String> PUBLIC_GET_PATTERNS = List.of(
            "/pmsSpu",
            "/pmsSpu/page",
            "/pmsSpu/{id}",
            "/categories",
            "/categories/page",
            "/categories/{id}",
            // P1-3 新增读接口（只放 GET；/pmsSpu/filter、/pmsSpu/search 是 POST，不进白名单）
            "/pmsParamItem/panel/{categoryId}",
            "/pmsSpuParamValue/spu/{spuId}",
            "/pmsBrand",
            "/pmsBrand/{id}",
            "/pmsTag/search",
            // 详情页展示某商品的标签（只读）
            "/pmsSpuTag/spu/{spuId}",
            // 详情页规格选择区：某商品的 SKU（只读；父商品未公开返回空）
            "/pmsSku/spu/{spuId}"
    );

    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 0. OPTIONS 预检放行
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }

        // 1. 匿名可读白名单（仅 GET）：在取 token 之前，放行不校验 token
        if (HttpMethod.GET.matches(request.getMethod())
                && isPublicGet(request.getRequestURI())) {
            return true;
        }

        // 2. 取 token
        String token = request.getHeader(HEADER);
        if (token == null || token.isBlank()) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }

        // 3. 认证：解析 token、写 UserContext
        String role;
        try {
            if (token.startsWith(PREFIX)) {
                token = token.substring(PREFIX.length());
            }
            Claims claims = JwtUtil.parseToken(token);
            Object userIdObj = claims.get("userId");
            if (userIdObj == null) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return false;
            }
            role = claims.get("role", String.class);
            String username = claims.get("username", String.class);
            UserContext.set(Long.valueOf(userIdObj.toString()), username, role);
        } catch (Exception e) {
            // 过期、伪造、格式错误统一按未登录处理
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }

        // 4. 角色校验：非 HandlerMethod（静态资源等）已认证，直接过
        if (!(handler instanceof HandlerMethod hm)) {
            return true;
        }
        RequireRole required = hm.getMethodAnnotation(RequireRole.class);
        if (required == null) {
            required = hm.getBeanType().getAnnotation(RequireRole.class);
        }
        if (required == null) {
            return true;   // 无注解 = 只需登录
        }

        // 5. 权限不满足 → 写 403（在 try 之外，避免 IOException 被改写成 401）
        boolean allowed = role != null
                && Arrays.stream(required.value()).anyMatch(role::equals);
        if (!allowed) {
            writeForbidden(response);
            return false;
        }
        return true;
    }

    private boolean isPublicGet(String uri) {
        return PUBLIC_GET_PATTERNS.stream().anyMatch(p -> pathMatcher.match(p, uri));
    }

    private void writeForbidden(HttpServletResponse response) {
        try {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setCharacterEncoding("UTF-8");                    // 必须在 getWriter 之前
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":403,\"msg\":\"无权限访问\"}");
        } catch (IOException e) {
            // 写响应失败：此时响应状态已被 setStatus(403)，用户至少拿到 403，
            // 不覆盖回 401
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        // 必须清理，避免线程复用导致用户身份串号
        UserContext.clear();
    }
}
