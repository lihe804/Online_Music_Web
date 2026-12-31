package com.soundemotion.service;

import com.soundemotion.common.exception.ApiException;
import com.soundemotion.model.dto.LoginDTO;
import com.soundemotion.model.dto.RegisterDTO;
import com.soundemotion.model.entity.UserDO;

/**
 * 用户认证业务接口：定义注册与登录业务契约。
 *
 * <p>遵循《阿里巴巴 Java 开发手册》：Service 层对外暴露接口，Controller 面向接口注入，
 * 具体实现放在 service.impl 包下的 AuthServiceImpl。</p>
 */
public interface AuthService {

    /**
     * 用户注册（BCrypt 加密密码后写入数据库）。
     *
     * @param request 注册请求 DTO
     * @return 注册成功的用户 DO
     * @throws ApiException 邮箱已存在时抛出 HTTP 409 EMAIL_ALREADY_EXISTS
     */
    UserDO register(RegisterDTO request);

    /**
     * 校验邮箱与密码。
     *
     * @param request 登录请求 DTO
     * @return 认证通过的用户 DO
     * @throws ApiException 账号或密码错误时抛出 HTTP 401 INVALID_CREDENTIALS
     */
    UserDO login(LoginDTO request);
}
