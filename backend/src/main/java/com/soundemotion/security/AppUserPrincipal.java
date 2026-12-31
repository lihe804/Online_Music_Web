package com.soundemotion.security;

import com.soundemotion.model.entity.UserDO;
import java.io.Serializable;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import com.soundemotion.service.AuthService;

/**
 * 当前登录用户在 Spring Security 上下文中的身份主体（Principal）。
 *
 * <p>作为 record 实现 {@link UserDetails}，序列化保存在 HttpSession 中，包含用户 ID、邮箱、昵称和角色，
 * 不含密码哈希。业务代码（如评论删除权限判断）可通过 {@link #current()} 随时获取当前登录人。</p>
 *
 * @param id          用户主键 ID
 * @param email       邮箱
 * @param displayName 昵称
 * @param role        角色字符串（USER / ADMIN）
 */
public record AppUserPrincipal(String id, String email, String displayName, String role) implements UserDetails, Serializable {

    /**
     * 从数据库 UserDO 构建身份主体。
     */
    public static AppUserPrincipal from(UserDO user) {
        return new AppUserPrincipal(user.getId(), user.getEmail(), user.getDisplayName(), user.getRole().name());
    }

    /**
     * 从当前线程的 SecurityContextHolder 获取已登录用户身份。
     *
     * @return 已登录返回 AppUserPrincipal；游客（未登录）或匿名令牌返回 null
     */
    public static AppUserPrincipal current() {
        var authentication = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof AppUserPrincipal principal) {
            return principal;
        }
        return null;
    }

    /** @return 当前身份是否为管理员 */
    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }

    /** Spring Security 权限接口：返回形如 ROLE_USER / ROLE_ADMIN 的权限列表。 */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    /** 密码不落内存，返回 null（登录密码校验已在 AuthService 中完成）。 */
    @Override
    public String getPassword() {
        return null;
    }

    /** Spring Security 约定的用户名字段，这里返回邮箱。 */
    @Override
    public String getUsername() {
        return email;
    }
}
