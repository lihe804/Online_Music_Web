package com.soundemotion.model.entity;

import java.time.Instant;
import com.soundemotion.dao.UserMapper;
import com.soundemotion.model.enums.UserRoleEnum;

/**
 * 用户实体（对应数据库表 app_users 的一行记录）。
 *
 * <p>纯 POJO，不使用 JPA 注解；字段与数据库列的映射由 MyBatis 的
 * {@code mapper/UserMapper.xml} 中 {@code UserResultMap} 显式配置。</p>
 */
public class UserDO {

    /** 用户主键，格式为 usr_ + 20 位随机字符 */
    private String id;

    /** 登录邮箱（小写规范化存储，表上有唯一约束 uk_app_users_email） */
    private String email;

    /** 用户对外展示昵称（1–24 个字符） */
    private String displayName;

    /** BCrypt 密码哈希（不可逆，绝不直接返回给前端） */
    private String passwordHash;

    /** 用户头像 URL（可为空，未设置时前端显示占位头像） */
    private String avatarUrl;

    /** 用户角色（USER 普通用户 / ADMIN 管理员，对应 MySQL ENUM 或 VARCHAR） */
    private UserRoleEnum role;

    /** 账号注册时间（UTC 时间，写入数据库后不再修改） */
    private Instant createdAt;

    /**
     * MyBatis 反射实例化用的无参构造方法。
     */
    public UserDO() {
    }

    /**
     * 创建完整用户对象（注册与初始化管理员时使用）。
     *
     * @param id           用户主键
     * @param email        规范化邮箱
     * @param displayName  展示昵称
     * @param passwordHash BCrypt 密码哈希
     * @param role         用户角色
     * @param createdAt    注册时间（UTC）
     */
    public UserDO(String id, String email, String displayName, String passwordHash, UserRoleEnum role, Instant createdAt) {
        this.id = id;
        this.email = email;
        this.displayName = displayName;
        this.passwordHash = passwordHash;
        this.role = role;
        this.createdAt = createdAt;
    }

    /** @return 用户主键 */
    public String getId() {
        return id;
    }

    /** @param id 用户主键 */
    public void setId(String id) {
        this.id = id;
    }

    /** @return 登录邮箱 */
    public String getEmail() {
        return email;
    }

    /** @param email 登录邮箱 */
    public void setEmail(String email) {
        this.email = email;
    }

    /** @return 展示昵称 */
    public String getDisplayName() {
        return displayName;
    }

    /** @param displayName 展示昵称 */
    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    /** @return BCrypt 密码哈希 */
    public String getPasswordHash() {
        return passwordHash;
    }

    /** @param passwordHash BCrypt 密码哈希 */
    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    /** @return 头像 URL */
    public String getAvatarUrl() {
        return avatarUrl;
    }

    /** @param avatarUrl 头像 URL */
    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    /** @return 用户角色 */
    public UserRoleEnum getRole() {
        return role;
    }

    /** @param role 用户角色 */
    public void setRole(UserRoleEnum role) {
        this.role = role;
    }

    /** @return 注册时间（UTC） */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /** @param createdAt 注册时间（UTC） */
    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
