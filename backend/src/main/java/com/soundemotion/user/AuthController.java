package com.soundemotion.user;

import com.soundemotion.common.ApiEnvelopes.DataEnvelope;
import com.soundemotion.security.AppUserPrincipal;
import com.soundemotion.security.SecurityProperties;
import com.soundemotion.user.dto.AuthDtos.LoginRequest;
import com.soundemotion.user.dto.AuthDtos.RegisterRequest;
import com.soundemotion.user.dto.UserDtos.MeResponse;
import com.soundemotion.user.dto.UserDtos.UserResponse;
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

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;
    private final SecurityContextRepository securityContextRepository;
    private final SecurityProperties securityProperties;
    private final String sessionCookieName;

    public AuthController(AuthService authService, UserRepository userRepository,
                          SecurityContextRepository securityContextRepository,
                          SecurityProperties securityProperties,
                          @Value("${server.servlet.session.cookie.name:SOUND_EMOTION_SESSION}") String sessionCookieName) {
        this.authService = authService;
        this.userRepository = userRepository;
        this.securityContextRepository = securityContextRepository;
        this.securityProperties = securityProperties;
        this.sessionCookieName = sessionCookieName;
    }

    @PostMapping("/register")
    public ResponseEntity<DataEnvelope<UserResponse>> register(@Valid @RequestBody RegisterRequest body,
                                                               HttpServletRequest request,
                                                               HttpServletResponse response) {
        UserEntity user = authService.register(body);
        UserResponse userResponse = establishSession(user, request, response);
        return ResponseEntity.status(HttpStatus.CREATED).body(new DataEnvelope<>(userResponse));
    }

    @PostMapping("/login")
    public DataEnvelope<UserResponse> login(@Valid @RequestBody LoginRequest body,
                                            HttpServletRequest request,
                                            HttpServletResponse response) {
        UserEntity user = authService.login(body);
        return new DataEnvelope<>(establishSession(user, request, response));
    }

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

    @GetMapping("/me")
    public DataEnvelope<MeResponse> me() {
        AppUserPrincipal principal = AppUserPrincipal.current();
        if (principal == null) {
            return new DataEnvelope<>(new MeResponse(false, null));
        }
        return userRepository.findById(principal.id())
                .map(user -> new DataEnvelope<>(new MeResponse(true, UserResponse.from(user))))
                .orElseGet(() -> new DataEnvelope<>(new MeResponse(false, null)));
    }

    private UserResponse establishSession(UserEntity user, HttpServletRequest request, HttpServletResponse response) {
        AppUserPrincipal principal = AppUserPrincipal.from(user);
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        request.getSession(true);
        request.changeSessionId();
        securityContextRepository.saveContext(context, request, response);
        return UserResponse.from(user);
    }
}
