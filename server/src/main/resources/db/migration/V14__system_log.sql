-- Migration V14: Create system log table for auditing and tracking service method operations
-- Managed through Flyway

CREATE TABLE IF NOT EXISTS tblSystemLog (
    LogId BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    ServiceName VARCHAR(100) NOT NULL,
    MethodName VARCHAR(100) NOT NULL,
    LogLevel VARCHAR(20) NOT NULL DEFAULT 'INFO',
    Message TEXT NOT NULL,
    CreatedAt TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_system_log_service ON tblSystemLog(ServiceName, MethodName);
CREATE INDEX IF NOT EXISTS idx_system_log_created_at ON tblSystemLog(CreatedAt DESC);

GRANT SELECT, INSERT ON tblSystemLog TO unipass_app;
