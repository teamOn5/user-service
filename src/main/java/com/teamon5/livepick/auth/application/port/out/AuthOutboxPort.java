package com.teamon5.livepick.auth.application.port.out;

import com.teamon5.livepick.auth.domain.event.UserLoggedInEvent;
import com.teamon5.livepick.auth.domain.event.UserLoggedOutEvent;
import com.teamon5.livepick.auth.domain.event.UserSoftDeletedEvent;
import com.teamon5.livepick.auth.domain.event.UserSignedUpEvent;

/**
 * 인증 도메인 이벤트 Outbox 저장 아웃바운드 포트
 */
public interface AuthOutboxPort {

    void saveLoggedIn(UserLoggedInEvent event);

    void saveLoggedOut(UserLoggedOutEvent event);

    void saveSoftDeleted(UserSoftDeletedEvent event);

    void saveSignedUp(UserSignedUpEvent event);
}
