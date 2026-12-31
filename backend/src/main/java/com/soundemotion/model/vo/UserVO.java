package com.soundemotion.model.vo;

import com.soundemotion.model.entity.UserDO;
import java.time.format.DateTimeFormatter;

/**
 * 用户信息视图对象（VO = View Object，返回给前端展示，永不包含密码哈希）。
 *
 * @param id          用户主键
 * @param email       邮箱
 * @param displayName 昵称
 * @param avatarUrl   头像 URL
 * @param role        角色名（USER / ADMIN）
 * @param createdAt   注册时间（UTC ISO-8601 字符串）
 */
public record UserVO(
        String id,
        String email,
        String displayName,
        String avatarUrl,
        String role,
        String createdAt
) {
    /**
     * 静态工厂方法：将数据库 UserDO 转换为脱敏的 UserVO。
     *
     * @param entity 数据库用户 DO 对象
     * @return 用户视图对象
     */
    public static UserVO from(UserDO entity) {
        return new UserVO(
                entity.getId(),
                entity.getEmail(),
                entity.getDisplayName(),
                entity.getAvatarUrl(),
                entity.getRole().name(),
                DateTimeFormatter.ISO_INSTANT.format(entity.getCreatedAt())
        );
    }
}
