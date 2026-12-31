package com.soundemotion.controller;

import com.soundemotion.common.result.ApiEnvelopes.DataEnvelope;
import com.soundemotion.security.AppUserPrincipal;
import com.soundemotion.config.SecurityProperties;
import com.soundemotion.model.dto.LoginDTO;
import com.soundemotion.model.dto.RegisterDTO;
import com.soundemotion.model.vo.MeVO;
import com.soundemotion.model.vo.UserVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.soundemotion.dao.UserMapper;
import com.soundemotion.model.entity.UserDO;
import com.soundemotion.service.AuthService;

/**
 * 认证控制器：对外提供注册、登录、退出登录和查询当前登录状态 4 个 HTTP 接口。
 *
 * <p>路径前缀：/api/v1/auth。会话基于 HttpSession + HttpOnly Cookie（默认名 SOUND_EMOTION_SESSION）。</p>
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final UserMapper userMapper;
    private final SecurityContextRepository securityContextRepository;
    private final SecurityProperties securityProperties;
    /** Session Cookie 名称，供退出登录时下发同名过期 Cookie 清除浏览器凭证 */
    private final String sessionCookieName;

    /**
     * 构造认证控制器。
     *
     * @param authService                认证业务服务
     * @param userMapper             用户表 MyBatis Mapper
     * @param securityContextRepository  Spring Security 会话上下文仓库
     * @param securityProperties         安全开关配置（如 Cookie 是否开启 Secure）
     * @param sessionCookieName          Session Cookie 名称
     */
    public AuthController(AuthService authService, UserMapper userMapper,
                          SecurityContextRepository securityContextRepository,
                          SecurityProperties securityProperties,
                          @Value("${server.servlet.session.cookie.name:SOUND_EMOTION_SESSION}") String sessionCookieName) {
        this.authService = authService;
        this.userMapper = userMapper;
        this.securityContextRepository = securityContextRepository;
        this.securityProperties = securityProperties;
        this.sessionCookieName = sessionCookieName;
    }

    /**
     * 用户注册接口：注册成功即自动登录并下发会话 Cookie。
     *
     * @param body     注册请求（邮箱、昵称、密码）
     * @param request  当前 HTTP 请求
     * @param response 当前 HTTP 响应
     * @return HTTP 201 及新用户信息
     */
    @PostMapping("/register")
    public ResponseEntity<DataEnvelope<UserVO>> register(@Valid @RequestBody RegisterDTO body,
                                                               HttpServletRequest request,
                                                               HttpServletResponse response) {
        UserDO user = authService.register(body);
        UserVO userResponse = establishSession(user, request, response);
        return ResponseEntity.status(HttpStatus.CREATED).body(new DataEnvelope<>(userResponse));
    }

    /**
     * 用户登录接口：校验密码通过后建立会话并返回用户信息。
     *
     * @param body     登录请求（邮箱、密码）
     * @param request  当前 HTTP 请求
     * @param response 当前 HTTP 响应
     * @return HTTP 200 及登录用户信息
     */
    @PostMapping("/login")
    public DataEnvelope<UserVO> login(@Valid @RequestBody LoginDTO body,
                                            HttpServletRequest request,
                                            HttpServletResponse response) {
        UserDO user = authService.login(body);
        return new DataEnvelope<>(establishSession(user, request, response));
    }

    /**
     * 退出登录接口：清空 SecurityContext、销毁服务端 Session 并下发 Max-Age=0 的 Cookie 清除客户端会话。
     *
     * @param request  当前 HTTP 请求
     * @param response 当前 HTTP 响应
     * @return HTTP 204 空响应
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        ResponseCookie expiredCookie = ResponseCookie.from(sessionCookieName, "")
                .maxAge(Duration.ZERO)
                .path("/")
                .httpOnly(true)
                .secure(securityProperties.secureCookies())
                .sameSite("Lax")
                .build();
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, expiredCookie.toString())
                .build();
    }

    /**
     * 查询当前会话状态（前端刷新页面时用于恢复登录态）。
     *
     * <p>未登录或数据库中对应用户已被删除时，均返回 authenticated=false 而非报错。</p>
     *
     * @return 登录状态与用户信息包装
     */
    @GetMapping("/me")
    public DataEnvelope<MeVO> me() {
        AppUserPrincipal principal = AppUserPrincipal.current();
        if (principal == null) {
            return new DataEnvelope<>(new MeVO(false, null));
        }
        return userMapper.findById(principal.id())
                .map(user -> new DataEnvelope<>(new MeVO(true, UserVO.from(user))))
                .orElseGet(() -> new DataEnvelope<>(new MeVO(false, null)));
    }

    /**
     * 建立登录会话：生成带用户权限的认证令牌、创建新 Session 并轮换 SessionId（防御 Session 固定攻击）。
     *
     * @param user     已通过认证的 DB 用户实体
     * @param request  当前 HTTP 请求
     * @param response 当前 HTTP 响应
     * @return 返回给前端的用户信息 DTO
     */
    private UserVO establishSession(UserDO user, HttpServletRequest request, HttpServletResponse response) {
        AppUserPrincipal principal = AppUserPrincipal.from(user);
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        request.getSession(true);
        request.changeSessionId();
        securityContextRepository.saveContext(context, request, response);
        return UserVO.from(user);
    }
}
