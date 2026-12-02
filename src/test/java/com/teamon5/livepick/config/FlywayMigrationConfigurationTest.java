package com.teamon5.livepick.config;

import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FlywayMigrationConfigurationTest {

    @Test
    void acceptsServiceTablesThatAppearOnTheSecondReadAfterV1() {
        FlywayMigrationConfiguration.SchemaState observed = new FlywayMigrationConfiguration.SchemaState(
            Set.of("flyway_schema_history"), Set.of(), true
        );
        FlywayMigrationConfiguration.SchemaState refreshed = new FlywayMigrationConfiguration.SchemaState(
            Set.of("flyway_schema_history", "users", "auth_outbox"), Set.of(), true
        );
        AtomicInteger reads = new AtomicInteger();

        FlywayMigrationConfiguration.SchemaState result = FlywayMigrationConfiguration.rereadAppliedV1Schema(
            observed,
            () -> {
                reads.incrementAndGet();
                return refreshed;
            }
        );

        assertThat(result).isSameAs(refreshed);
        assertThat(reads).hasValue(1);
    }

    @Test
    void rejectsWhenServiceTablesAreStillMissingOnTheSecondReadAfterV1() {
        FlywayMigrationConfiguration.SchemaState observed = new FlywayMigrationConfiguration.SchemaState(
            Set.of("flyway_schema_history"), Set.of(), true
        );

        assertThatThrownBy(() -> FlywayMigrationConfiguration.rereadAppliedV1Schema(
            observed,
            () -> new FlywayMigrationConfiguration.SchemaState(Set.of("flyway_schema_history"), Set.of(), true)
        ))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("Flyway V1 is recorded");
    }

    @Test
    void rejectsMigrationWhenLegacyUsersHaveDuplicateActiveEmails() {
        FlywayMigrationConfiguration.SchemaState legacy = new FlywayMigrationConfiguration.SchemaState(
            Set.of("users", "auth_outbox"), Set.of("id", "email", "status"), false
        );

        assertThatThrownBy(() -> FlywayMigrationConfiguration.ensureNoDuplicateActiveEmailsBeforeMigration(
            legacy, () -> true
        ))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("Duplicate ACTIVE emails");
    }

    @Test
    void skipsDuplicateCheckWhenActiveEmailColumnAlreadyExists() {
        FlywayMigrationConfiguration.SchemaState migrated = new FlywayMigrationConfiguration.SchemaState(
            Set.of("users", "auth_outbox"), Set.of("id", "email", "active_email", "status"), true
        );

        FlywayMigrationConfiguration.ensureNoDuplicateActiveEmailsBeforeMigration(
            migrated, () -> { throw new AssertionError("Should not query when active_email exists"); }
        );
    }
}
