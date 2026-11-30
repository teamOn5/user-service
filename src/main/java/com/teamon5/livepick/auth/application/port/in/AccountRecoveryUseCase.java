package com.teamon5.livepick.auth.application.port.in;

import com.teamon5.livepick.auth.domain.vo.EmailAddress;
import com.teamon5.livepick.auth.domain.vo.RawPassword;
import java.time.Instant;

/**
 * 아이디 찾기 및 비밀번호 재설정 유스케이스
 */
public interface AccountRecoveryUseCase {

    FindIdResult findId(FindIdCommand command);

    void resetPassword(ResetPasswordCommand command);

    record FindIdCommand(EmailAddress email, String proofToken) {
    }

    record FindIdResult(String maskedEmail, String loginId, Instant createdAt) {
    }

    record ResetPasswordCommand(EmailAddress email, String proofToken, RawPassword newPassword) {
    }
}
