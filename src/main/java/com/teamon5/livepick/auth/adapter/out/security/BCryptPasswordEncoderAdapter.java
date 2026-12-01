package com.teamon5.livepick.auth.adapter.out.security;

import com.teamon5.livepick.auth.application.port.out.PasswordEncoderPort;
import com.teamon5.livepick.auth.domain.vo.RawPassword;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * BCrypt 기반 비밀번호 해싱·검증 어댑터
 */
@Component
public class BCryptPasswordEncoderAdapter implements PasswordEncoderPort {

    private final BCryptPasswordEncoder delegate = new BCryptPasswordEncoder();

    @Override
    public String encode(RawPassword rawPassword) {
        return delegate.encode(rawPassword.value());
    }

    @Override
    public boolean matches(String rawPassword, String encodedPassword) {
        if (rawPassword == null || encodedPassword == null) {
            return false;
        }
        return delegate.matches(rawPassword, encodedPassword);
    }
}
