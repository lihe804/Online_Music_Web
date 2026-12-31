package com.soundemotion.model.enums;

/**
 * 用户角色枚举，对应数据库 app_users.user_role 列。
 *
 * <p>MyBatis 默认 EnumTypeHandler 按枚举常量名称（name()）与字符串相互转换，
 * 与 MySQL 中的 ENUM('ADMIN','USER') 列类型天然兼容。</p>
 */
public enum UserRoleEnum {
    /** 普通注册用户 */
    USER,
    /** 管理员（拥有删除任意评论、种子初始化管理等权限） */
    ADMIN
}
