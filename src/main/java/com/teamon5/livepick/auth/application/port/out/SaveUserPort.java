package com.teamon5.livepick.auth.application.port.out;

import com.teamon5.livepick.auth.domain.model.User;

/**
 * 사용자 저장 아웃바운드 포트
 */
public interface SaveUserPort {

    User save(User user);
}
