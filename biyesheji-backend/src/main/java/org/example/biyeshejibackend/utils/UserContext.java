package org.example.biyeshejibackend.utils;

/**
 * 当前登录用户上下文。
 * <p>
 * {@link ThreadLocal} 保证每个请求线程持有自己的登录信息（userId + username + role），
 * Controller 里直接 {@code UserContext.getUserId()} / {@code getUsername()} / {@code getRole()} 即可。
 * <p>
 * <b>必须在请求结束时清理</b>（拦截器 afterCompletion 里调用 {@link #clear()}），
 * 否则线程池复用会造成用户身份串号。
 * <p>
 * 注意：{@code role} / {@code username} 来自 JWT claim；改造前签发的旧 token 没有 role claim，
 * {@link #getRole()} 会返回 {@code null}，此时带 {@code @RequireRole} 的接口一律拒绝。
 */
public final class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(Long userId, String username, String role) {
        HOLDER.set(new LoginUser(userId, username, role));
    }

    public static Long getUserId() {
        LoginUser user = HOLDER.get();
        return user == null ? null : user.userId();
    }

    public static String getUsername() {
        LoginUser user = HOLDER.get();
        return user == null ? null : user.username();
    }

    public static String getRole() {
        LoginUser user = HOLDER.get();
        return user == null ? null : user.role();
    }

    public static void clear() {
        HOLDER.remove();
    }

    /** 当前请求的登录用户信息 */
    public record LoginUser(Long userId, String username, String role) {
    }
}
