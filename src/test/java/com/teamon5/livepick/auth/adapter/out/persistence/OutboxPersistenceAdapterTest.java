package com.teamon5.livepick.auth.adapter.out.persistence;

import com.teamon5.livepick.auth.domain.event.UserLoggedInEvent;
import com.teamon5.livepick.auth.domain.event.UserLoggedOutEvent;
import com.teamon5.livepick.auth.domain.event.UserSoftDeletedEvent;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OutboxPersistenceAdapterTest {

    private static final Instant NOW = Instant.parse("2026-11-30T06:00:00Z");

    @Mock
    private AuthOutboxJpaRepository authOutboxJpaRepository;

    @InjectMocks
    private OutboxPersistenceAdapter adapter;

    @Test
    void savesLoggedInEventAsUnpublishedOutbox() {
        adapter.saveLoggedIn(new UserLoggedInEvent("evt-1", "uuid-1", "GENERAL", NOW));

        ArgumentCaptor<AuthOutboxJpaEntity> captor = ArgumentCaptor.forClass(AuthOutboxJpaEntity.class);
        verify(authOutboxJpaRepository).save(captor.capture());

        AuthOutboxJpaEntity saved = captor.getValue();
        assertThat(saved.getEventId()).isEqualTo("evt-1");
        assertThat(saved.getEventType()).isEqualTo("USER_LOGGED_IN");
        assertThat(saved.getAggregateId()).isEqualTo("uuid-1");
        assertThat(saved.isPublished()).isFalse();
        assertThat(saved.getPayload()).contains("\"loginType\":\"GENERAL\"");
    }

    @Test
    void savesLoggedOutAndSoftDeletedEvents() {
        adapter.saveLoggedOut(new UserLoggedOutEvent("evt-2", "uuid-1", NOW));
        adapter.saveSoftDeleted(new UserSoftDeletedEvent("evt-3", "uuid-1", NOW));

        ArgumentCaptor<AuthOutboxJpaEntity> captor = ArgumentCaptor.forClass(AuthOutboxJpaEntity.class);
        verify(authOutboxJpaRepository, org.mockito.Mockito.times(2)).save(captor.capture());

        assertThat(captor.getAllValues())
            .extracting(AuthOutboxJpaEntity::getEventType)
            .containsExactly("USER_LOGGED_OUT", "USER_SOFT_DELETED");
    }
}
