package com.soundemotion.user;

import com.soundemotion.common.ApiException;
import com.soundemotion.user.dto.AuthDtos.LoginRequest;
import com.soundemotion.user.dto.AuthDtos.RegisterRequest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String timingDummyHash;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.timingDummyHash = passwordEncoder.encode("timing-equalizer-password");
    }

    @Transactional
    public UserEntity register(RegisterRequest request) {
        String email = request.email();
        if (userRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_EXISTS", "该邮箱已注册");
        }
        UserEntity user = new UserEntity(
                "usr_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20),
                email,
                request.displayName(),
                passwordEncoder.encode(request.password()),
                UserRole.USER,
                Instant.now().truncatedTo(ChronoUnit.MILLIS)
        );
        try {
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_EXISTS", "该邮箱已注册");
        }
    }

    @Transactional(readOnly = true)
    public UserEntity login(LoginRequest request) {
        UserEntity user = userRepository.findByEmail(request.email()).orElse(null);
        if (user == null) {
            passwordEncoder.matches(request.password(), timingDummyHash);
            throw invalidCredentials();
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw invalidCredentials();
        }
        return user;
    }

    private ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "邮箱或密码错误");
    }
}
