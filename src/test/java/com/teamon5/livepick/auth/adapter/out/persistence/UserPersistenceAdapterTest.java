package com.teamon5.livepick.auth.adapter.out.persistence;

import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import com.teamon5.livepick.auth.domain.model.User;
import com.teamon5.livepick.auth.domain.model.UserRole;
import com.teamon5.livepick.auth.domain.model.UserStatus;
import com.teamon5.livepick.auth.domain.vo.EmailAddress;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class UserPersistenceAdapterTest {

    private static final Instant NOW = Instant.parse("2026-11-30T06:00:00Z");

    @Mock
    private UserJpaRepository userJpaRepository;

    @InjectMocks
    private UserPersistenceAdapter adapter;

    @Test
    void mapsDomainToEntityAndBackOnSave() {
        User domain = User.registerGeneral(
            "uuid-1", "livepick1", EmailAddress.of("User@Example.com"),
            "$2a$10$hash", "닉네임", UserRole.MEMBER, NOW
        );
        given(userJpaRepository.saveAndFlush(any(UserJpaEntity.class)))
            .willAnswer(invocation -> invocation.getArgument(0));

        User saved = adapter.save(domain);

        assertThat(saved.getUserUuid()).isEqualTo("uuid-1");
        assertThat(saved.getActiveLoginId()).isEqualTo("livepick1");
        assertThat(saved.getEmail().value()).isEqualTo("user@example.com");
    }

    @Test
    void translatesDataIntegrityViolationToDuplicateLoginId() {
        User domain = User.registerGeneral(
            "uuid-1", "livepick1", EmailAddress.of("user@example.com"),
            "$2a$10$hash", "닉네임", UserRole.MEMBER, NOW
        );
        given(userJpaRepository.saveAndFlush(any(UserJpaEntity.class)))
            .willThrow(new DataIntegrityViolationException("uk_users_active_login_id"));

        assertThatThrownBy(() -> adapter.save(domain))
            .isInstanceOf(BusinessException.class)
            .extracting(e -> ((BusinessException) e).getErrorCode())
            .isEqualTo(AuthErrorCode.DUPLICATE_LOGIN_ID);
    }

    @Test
    void rethrowsOtherDataIntegrityViolationsWithoutTranslating() {
        User domain = User.registerGeneral(
            "uuid-1", "livepick1", EmailAddress.of("user@example.com"),
            "$2a$10$hash", "닉네임", UserRole.MEMBER, NOW
        );
        DataIntegrityViolationException otherViolation =
            new DataIntegrityViolationException("uk_users_user_uuid");
        given(userJpaRepository.saveAndFlush(any(UserJpaEntity.class)))
            .willThrow(otherViolation);

        assertThatThrownBy(() -> adapter.save(domain))
            .isSameAs(otherViolation);
    }

    @Test
    void findActiveByEmailQueriesActiveStatus() {
        UserJpaEntity entity = UserJpaEntity.fromDomain(User.registerGeneral(
            "uuid-1", "livepick1", EmailAddress.of("user@example.com"),
            "$2a$10$hash", "닉네임", UserRole.MEMBER, NOW
        ));
        given(userJpaRepository.findByEmailAndStatus("user@example.com", UserStatus.ACTIVE))
            .willReturn(Optional.of(entity));

        Optional<User> found = adapter.findActiveByEmail(EmailAddress.of("USER@EXAMPLE.COM"));

        assertThat(found).isPresent();
        assertThat(found.get().getUserUuid()).isEqualTo("uuid-1");
    }

    @Test
    void checksNonDeletedAndRecentlyDeletedByEmail() {
        Instant since = NOW.minusSeconds(60);
        given(userJpaRepository.existsByEmailAndStatusNot("user@example.com", UserStatus.DELETED))
            .willReturn(true);
        given(userJpaRepository.existsByEmailAndStatusAndDeletedAtAfter("deleted@example.com", UserStatus.DELETED, since))
            .willReturn(true);

        assertThat(adapter.existsNonDeletedByEmail(EmailAddress.of("USER@EXAMPLE.COM"))).isTrue();
        assertThat(adapter.existsRecentlyDeletedByEmail(EmailAddress.of("DELETED@EXAMPLE.COM"), since)).isTrue();
    }
}
