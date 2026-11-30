package com.teamon5.livepick.auth.application.port.out;

import com.teamon5.livepick.auth.domain.vo.RawPassword;

/**
 * 비밀번호 해싱·검증 아웃바운드 포트
 */
public interface PasswordEncoderPort {

    String encode(RawPassword rawPassword);

    boolean matches(String rawPassword, String encodedPassword);
}
