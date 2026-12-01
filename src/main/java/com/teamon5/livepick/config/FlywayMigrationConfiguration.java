package com.teamon5.livepick.config;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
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
                throw new IllegalStateException(
                    "Flyway history exists but the expected users and auth_outbox tables are missing"
                );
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
        flyway.migrate();
        SchemaState migrated = readSchemaState(dataSource);
        if (!migrated.tables().contains(USERS_TABLE)
            || !migrated.tables().contains(OUTBOX_TABLE)
            || !migrated.userColumns().contains(ACTIVE_EMAIL_COLUMN)) {
            throw new IllegalStateException("Flyway completed without the expected user-service schema");
        }
    }

    private static SchemaState readSchemaState(DataSource dataSource) {
        Set<String> tableNames = new HashSet<>();
        Set<String> userColumns = new HashSet<>();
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
        } catch (SQLException ex) {
            throw new IllegalStateException("Unable to inspect the schema before Flyway migration", ex);
        }
        return new SchemaState(tableNames, userColumns);
    }

    private record SchemaState(Set<String> tables, Set<String> userColumns) { }
}
