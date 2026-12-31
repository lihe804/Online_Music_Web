package com.soundemotion.service.impl;

import com.soundemotion.common.exception.ApiException;
import com.soundemotion.model.dto.LoginDTO;
import com.soundemotion.model.dto.RegisterDTO;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.soundemotion.config.SecurityConfig;
import com.soundemotion.dao.UserMapper;
import com.soundemotion.model.entity.UserDO;
import com.soundemotion.model.enums.UserRoleEnum;
import com.soundemotion.service.AuthService;

/**
 * 认证业务服务：负责用户注册、密码登录校验与密码哈希处理。
 *
 * <p>安全设计：密码使用 BCrypt（cost=12）哈希存储；邮箱不存在时也执行一次虚拟哈希比对，
 * 使两种失败路径耗时接近，避免通过响应时间侧信道探测已注册邮箱。</p>
 */
@Service
public class AuthServiceImpl implements AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    /** 预生成的虚拟密码哈希，用于用户不存在时的等耗时比对 */
    private final String timingDummyHash;

    /**
     * 构造认证服务。
     *
     * @param userMapper  用户表 MyBatis Mapper
     * @param passwordEncoder BCrypt 密码编码器（由 SecurityConfig 提供）
     */
    public AuthServiceImpl(UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.timingDummyHash = passwordEncoder.encode("timing-equalizer-password");
    }

    /**
     * 注册新用户并持久化到 MySQL。
     *
     * <p>邮箱在进入本方法前已由 DTO 紧凑构造器规范化（去空格、转小写）。
     * 采用“先查重 + 依赖数据库唯一索引兜底”双重保障，防止并发请求重复注册同一邮箱。</p>
     *
     * @param request 注册请求（含邮箱、昵称、明文密码，密码不会落库）
     * @return 已入库的用户实体
     * @throws ApiException 邮箱已存在时抛出 HTTP 409（错误码 EMAIL_ALREADY_EXISTS）
     */
    @Transactional
    @Override
    public UserDO register(RegisterDTO request) {
        String email = request.email();
        if (userMapper.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_EXISTS", "该邮箱已注册");
        }
        UserDO user = new UserDO(
                "usr_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20),
                email,
                request.displayName(),
                passwordEncoder.encode(request.password()),
                UserRoleEnum.USER,
                Instant.now().truncatedTo(ChronoUnit.MILLIS)
        );
        try {
            userMapper.insert(user);
            return user;
        } catch (DataIntegrityViolationException ex) {
            // MyBatis-Spring 会把 MySQL 1062 唯一键冲突翻译成 DuplicateKeyException（属于 DataIntegrityViolationException）
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_EXISTS", "该邮箱已注册");
        }
    }

    /**
     * 校验邮箱与密码是否匹配。
     *
     * @param request 登录请求（邮箱与明文密码）
     * @return 验证通过的用户实体
     * @throws ApiException 邮箱不存在或密码不匹配时统一抛出 HTTP 401（错误码 INVALID_CREDENTIALS）
     */
    @Transactional(readOnly = true)
    @Override
    public UserDO login(LoginDTO request) {
        UserDO user = userMapper.findByEmail(request.email()).orElse(null);
        if (user == null) {
            passwordEncoder.matches(request.password(), timingDummyHash);
            throw invalidCredentials();
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw invalidCredentials();
        }
        return user;
    }

    /**
     * 构造统一的“邮箱或密码错误”异常，避免向攻击者泄露账号是否已注册。
     *
     * @return 401 业务异常实例
     */
    private ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "邮箱或密码错误");
    }
}
