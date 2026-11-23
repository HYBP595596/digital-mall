package org.example.biyeshejibackend.utils;

/**
 * 当前登录用户上下文。
 * <p>
 * {@link ThreadLocal} 保证每个请求线程持有自己的 userId，Controller 里
 * 直接 {@code UserContext.getUserId()} 即可，不用一层层传参。
 * <p>
 * <b>必须在请求结束时清理</b>（拦截器 afterCompletion 里调用 {@link #clear()}），
 * 否则线程池复用会造成用户身份串号。
 */
public final class UserContext {

    private static final ThreadLocal<Long> USER_HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void setUserId(Long userId) {
        USER_HOLDER.set(userId);
    }

    public static Long getUserId() {
        return USER_HOLDER.get();
    }

    public static void clear() {
        USER_HOLDER.remove();
    }
}
