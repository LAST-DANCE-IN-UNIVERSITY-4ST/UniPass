package vn.unipass.config;

import java.sql.SQLException;
import java.sql.Statement;
import org.flywaydb.core.api.callback.Callback;
import org.flywaydb.core.api.callback.Context;
import org.flywaydb.core.api.callback.Event;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class AppDatabaseRoleCallback implements Callback {

    private final String password;

    public AppDatabaseRoleCallback(@Value("${POSTGRES_APP_PASSWORD}") String password) {
        if (password.isBlank()) {
            throw new IllegalStateException("POSTGRES_APP_PASSWORD is required");
        }
        this.password = password;
    }

    @Override
    public boolean supports(Event event, Context context) {
        return event == Event.BEFORE_MIGRATE;
    }

    @Override
    public boolean canHandleInTransaction(Event event, Context context) {
        return true;
    }

    @Override
    public void handle(Event event, Context context) {
        try (Statement statement = context.getConnection().createStatement()) {
            statement.execute("""
                    DO $$
                    BEGIN
                      IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'unipass_app') THEN
                        CREATE ROLE unipass_app LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE;
                      END IF;
                    END
                    $$
                    """);
            statement.execute(
                    "ALTER ROLE unipass_app NOSUPERUSER NOCREATEDB NOCREATEROLE PASSWORD " + quoteLiteral(password));
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not prepare the application database role", exception);
        }
    }

    @Override
    public String getCallbackName() {
        return "app-database-role";
    }

    private static String quoteLiteral(String value) {
        return "'" + value.replace("'", "''") + "'";
    }
}
