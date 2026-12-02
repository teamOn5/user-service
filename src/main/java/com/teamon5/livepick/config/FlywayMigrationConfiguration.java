package com.teamon5.livepick.config;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FlywayMigrationConfiguration {

    private static final String FLYWAY_HISTORY_TABLE = "flyway_schema_history";
    private static final String USERS_TABLE = "users";
    private static final String OUTBOX_TABLE = "auth_outbox";
    private static final String ACTIVE_EMAIL_COLUMN = "active_email";
    private static final String ACTIVE_EMAIL_INDEX = "uk_users_active_email";

    @Bean
    FlywayMigrationStrategy userServiceFlywayMigrationStrategy(DataSource dataSource) {
        return flyway -> migrateKnownSchema(flyway, dataSource);
    }

    private static void migrateKnownSchema(Flyway flyway, DataSource dataSource) {
        SchemaState schema = readSchemaState(dataSource);
        Set<String> tables = schema.tables();
        boolean historyExists = tables.contains(FLYWAY_HISTORY_TABLE);
        boolean usersExists = tables.contains(USERS_TABLE);
        boolean outboxExists = tables.contains(OUTBOX_TABLE);

        if (historyExists) {
            if (!usersExists || !outboxExists) {
                if (schema.versionOneApplied()) {
                    rereadAppliedV1Schema(schema, () -> readSchemaState(dataSource));
                    migrateAndVerify(flyway, dataSource);
                    return;
                }
                if (tables.stream().anyMatch(table -> !table.equals(FLYWAY_HISTORY_TABLE)
                    && !table.equals(USERS_TABLE) && !table.equals(OUTBOX_TABLE))) {
                    throw new IllegalStateException(
                        "Flyway history exists in a non-empty schema without the expected user-service tables"
                    );
                }
                // Flyway can create its history table before V1; retry V1 after an interrupted first startup.
                migrateAndVerify(flyway, dataSource);
                return;
            }
            migrateAndVerify(flyway, dataSource);
            return;
        }

        if (tables.isEmpty()) {
            // No baseline is recorded for an empty schema: V1 creates both tables before later migrations run.
            migrateAndVerify(flyway, dataSource);
            return;
        }

        if (usersExists && outboxExists) {
            if (schema.userColumns().contains(ACTIVE_EMAIL_COLUMN)) {
                throw new IllegalStateException(
                    "active_email exists without Flyway history; reconcile the database migration state before startup"
                );
            }
            // This is the legacy user-service schema; baseline V1 so only incremental migrations execute.
            flyway.baseline();
            migrateAndVerify(flyway, dataSource);
            return;
        }

        throw new IllegalStateException(
            "Refusing to baseline a non-empty schema without both users and auth_outbox tables"
        );
    }

    private static void migrateAndVerify(Flyway flyway, DataSource dataSource) {
        SchemaState beforeMigration = readSchemaState(dataSource);
        ensureNoDuplicateActiveEmailsBeforeMigration(beforeMigration, () -> hasDuplicateActiveEmails(dataSource));
        flyway.migrate();
        SchemaState migrated = readSchemaState(dataSource);
        if (!migrated.tables().contains(USERS_TABLE)
            || !migrated.tables().contains(OUTBOX_TABLE)
            || !migrated.userColumns().contains(ACTIVE_EMAIL_COLUMN)
            || !hasUniqueActiveEmailIndex(dataSource)
            || hasInvalidActiveEmailRows(dataSource)) {
            throw new IllegalStateException("Flyway completed without the expected user-service schema");
        }
    }

    static SchemaState rereadAppliedV1Schema(SchemaState observed, Supplier<SchemaState> schemaReader) {
        if (!observed.versionOneApplied()) {
            throw new IllegalArgumentException("Flyway V1 must be recorded before rechecking the service schema");
        }
        SchemaState refreshed = schemaReader.get();
        if (!refreshed.tables().contains(USERS_TABLE) || !refreshed.tables().contains(OUTBOX_TABLE)) {
            throw new IllegalStateException(
                "Flyway V1 is recorded but the expected users and auth_outbox tables are missing"
            );
        }
        return refreshed;
    }

    static void ensureNoDuplicateActiveEmailsBeforeMigration(
        SchemaState beforeMigration,
        java.util.function.BooleanSupplier duplicateChecker
    ) {
        if (beforeMigration.tables().contains(USERS_TABLE)
            && !beforeMigration.userColumns().contains(ACTIVE_EMAIL_COLUMN)
            && duplicateChecker.getAsBoolean()) {
            throw new IllegalStateException(
                "Duplicate ACTIVE emails exist in users; resolve them before applying active_email migration"
            );
        }
    }

    private static boolean hasDuplicateActiveEmails(DataSource dataSource) {
        String sql = "SELECT 1 FROM users WHERE status = 'ACTIVE' GROUP BY email HAVING COUNT(*) > 1 LIMIT 1";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            return result.next();
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to check duplicate ACTIVE emails before migration", ex);
        }
    }

    private static boolean hasUniqueActiveEmailIndex(DataSource dataSource) {
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metadata = connection.getMetaData();
            try (ResultSet indexes = metadata.getIndexInfo(
                connection.getCatalog(), null, USERS_TABLE, false, false
            )) {
                while (indexes.next()) {
                    String indexName = indexes.getString("INDEX_NAME");
                    boolean nonUnique = indexes.getBoolean("NON_UNIQUE");
                    if (ACTIVE_EMAIL_INDEX.equalsIgnoreCase(indexName) && !nonUnique) {
                        return true;
                    }
                }
            }
            return false;
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to verify the active_email unique index", ex);
        }
    }

    private static boolean hasInvalidActiveEmailRows(DataSource dataSource) {
        String sql = "SELECT COUNT(*) FROM users WHERE "
            + "(status = 'ACTIVE' AND (active_email IS NULL OR active_email <> email)) "
            + "OR (status <> 'ACTIVE' AND active_email IS NOT NULL)";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            return result.next() && result.getLong(1) != 0;
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to verify active_email backfill", ex);
        }
    }

    private static SchemaState readSchemaState(DataSource dataSource) {
        Set<String> tableNames = new HashSet<>();
        Set<String> userColumns = new HashSet<>();
        boolean versionOneApplied = false;
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metadata = connection.getMetaData();
            try (ResultSet tables = metadata.getTables(connection.getCatalog(), null, "%", new String[] {"TABLE"})) {
                while (tables.next()) {
                    String name = tables.getString("TABLE_NAME");
                    if (name != null) {
                        tableNames.add(name.toLowerCase(Locale.ROOT));
                    }
                }
            }
            try (ResultSet columns = metadata.getColumns(connection.getCatalog(), null, "%", "%")) {
                while (columns.next()) {
                    String tableName = columns.getString("TABLE_NAME");
                    String columnName = columns.getString("COLUMN_NAME");
                    if (tableName != null && USERS_TABLE.equalsIgnoreCase(tableName) && columnName != null) {
                        userColumns.add(columnName.toLowerCase(Locale.ROOT));
                    }
                }
            }
            if (tableNames.contains(FLYWAY_HISTORY_TABLE)) {
                try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT COUNT(*) FROM " + FLYWAY_HISTORY_TABLE
                        + " WHERE version = '1' AND success = 1"
                ); ResultSet result = statement.executeQuery()) {
                    versionOneApplied = result.next() && result.getLong(1) > 0;
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to inspect the schema before Flyway migration", ex);
        }
        return new SchemaState(tableNames, userColumns, versionOneApplied);
    }

    record SchemaState(Set<String> tables, Set<String> userColumns, boolean versionOneApplied) { }
}
