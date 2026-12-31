package com.soundemotion.dao;

import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.soundemotion.model.entity.UserDO;

/**
 * 用户表 MyBatis Mapper 接口（操作 app_users 表）。
 *
 * <p>SQL 语句定义在 {@code src/main/resources/mapper/UserMapper.xml} 中，
 * XML 的 namespace 与本接口全限定名一致，方法名与 XML 中 statement id 一一对应。</p>
 */
@Mapper
public interface UserMapper {

    /**
     * 按用户主键查询用户。
     *
     * @param id 用户主键
     * @return 查询到则包装在 Optional 中返回；不存在返回 Optional.empty()
     */
    Optional<UserDO> findById(@Param("id") String id);

    /**
     * 按登录邮箱查询用户（用于登录校验、注册查重与管理员引导）。
     *
     * @param email 已转小写的规范化邮箱
     * @return 匹配的用户 Optional；不存在返回 Optional.empty()
     */
    Optional<UserDO> findByEmail(@Param("email") String email);

    /**
     * 判断指定邮箱是否已被注册。
     *
     * @param email 邮箱地址
     * @return 已存在返回 true，否则返回 false
     */
    boolean existsByEmail(@Param("email") String email);

    /**
     * 插入新用户记录。
     *
     * <p>说明：邮箱唯一约束冲突时由 Spring/MyBatis 抛出 DataIntegrityViolationException
     * 及其子类 DuplicateKeyException，由调用方捕获并转换为业务错误 409。</p>
     *
     * @param user 待插入的用户对象（全部非空字段已赋值）
     * @return 实际插入的行数（成功为 1）
     */
    int insert(UserDO user);
}
