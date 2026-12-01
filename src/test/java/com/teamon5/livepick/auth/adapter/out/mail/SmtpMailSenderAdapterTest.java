package com.teamon5.livepick.auth.adapter.out.mail;

import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import com.teamon5.livepick.auth.domain.vo.EmailAddress;
import com.teamon5.livepick.auth.domain.vo.OtpCode;
import com.teamon5.livepick.auth.domain.vo.VerificationPurpose;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class SmtpMailSenderAdapterTest {

    @Mock
    private JavaMailSender mailSender;

    @Test
    void sendsOtpEmailWithPurposeAndSixDigitCode() {
        SmtpMailSenderAdapter adapter = new SmtpMailSenderAdapter(mailSender, "noreply@livepick.site");

        adapter.sendOtp(EmailAddress.of("user@example.com"), VerificationPurpose.SIGNUP, OtpCode.of("482910"));

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        SimpleMailMessage msg = captor.getValue();
        assertThat(msg.getFrom()).isEqualTo("noreply@livepick.site");
        assertThat(msg.getTo()).containsExactly("user@example.com");
        assertThat(msg.getSubject()).contains("LivePick");
        assertThat(msg.getText()).contains("482910").contains("3분");
    }

    @Test
    void translatesMailExceptionToVerificationUnavailable() {
        SmtpMailSenderAdapter adapter = new SmtpMailSenderAdapter(mailSender, "noreply@livepick.site");
        doThrow(new MailSendException("SMTP timeout")).when(mailSender).send(any(SimpleMailMessage.class));

        assertThatThrownBy(() -> adapter.sendOtp(
            EmailAddress.of("user@example.com"),
            VerificationPurpose.RESET_PASSWORD,
            OtpCode.of("123456")
        ))
            .isInstanceOf(BusinessException.class)
            .extracting(e -> ((BusinessException) e).getErrorCode())
            .isEqualTo(AuthErrorCode.VERIFICATION_UNAVAILABLE);
    }
}
