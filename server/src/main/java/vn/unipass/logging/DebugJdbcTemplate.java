package vn.unipass.logging;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import javax.sql.DataSource;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.lang.Nullable;

/**
 * Same JdbcTemplate the repositories already use. During a request it keeps the SQL columns and the row members.
 */
public class DebugJdbcTemplate extends JdbcTemplate {

    public DebugJdbcTemplate(DataSource dataSource) {
        super(dataSource);
    }

    @Override
    public <T> T queryForObject(String sql, Class<T> requiredType, @Nullable Object... args) throws DataAccessException {
        try {
            T result = super.queryForObject(sql, requiredType, args);
            capture(sql, args, result);
            return result;
        } catch (RuntimeException exception) {
            capture(sql, args, "LỖI " + exception.getClass().getSimpleName());
            throw exception;
        }
    }

    @Override
    public <T> T queryForObject(String sql, RowMapper<T> rowMapper, @Nullable Object... args) throws DataAccessException {
        try {
            T result = super.queryForObject(sql, rowMapper, args);
            capture(sql, args, result);
            return result;
        } catch (RuntimeException exception) {
            capture(sql, args, "LỖI " + exception.getClass().getSimpleName());
            throw exception;
        }
    }

    @Override
    public <T> List<T> query(String sql, RowMapper<T> rowMapper, @Nullable Object... args) throws DataAccessException {
        List<T> result = super.query(sql, rowMapper, args);
        capture(sql, args, result);
        return result;
    }

    @Override
    public int update(String sql, @Nullable Object... args) throws DataAccessException {
        int result = super.update(sql, args);
        capture(sql, args, "số dòng=" + result);
        return result;
    }

    @Override
    public <T> List<T> queryForList(String sql, Class<T> elementType, @Nullable Object... args) throws DataAccessException {
        List<T> result = super.queryForList(sql, elementType, args);
        capture(sql, args, result);
        return result;
    }

    /** Repositories that build the statement themselves (allocation arrays) still leave a row in the trace. */
    @Override
    public int update(PreparedStatementCreator psc) throws DataAccessException {
        int rows = super.update(watched(psc));
        capture("update prepared-statement", new Object[0], "số dòng=" + rows);
        return rows;
    }

    @Override
    public void query(PreparedStatementCreator psc, RowCallbackHandler rch) throws DataAccessException {
        super.query(watched(psc), rs -> {
            captureRow(rs);
            rch.processRow(rs);
        });
    }

    private static PreparedStatementCreator watched(PreparedStatementCreator psc) {
        return connection -> {
            PreparedStatement statement = psc.createPreparedStatement(connection);
            noteStatement(statement);
            return statement;
        };
    }

    private static void noteStatement(PreparedStatement statement) {
        try {
            if (!DebugEntityBuffer.active()) {
                return;
            }
            String text = String.valueOf(statement).replaceAll("\\s+", " ").trim();
            if (skip(text)) {
                return;
            }
            if (text.length() > 4000) {
                text = text.substring(0, 4000) + "…";
            }
            DebugEntityBuffer.add(text);
        } catch (RuntimeException ignored) {
            // A debug line must not change the business call.
        }
    }

    private static void captureRow(ResultSet rs) {
        try {
            if (!DebugEntityBuffer.active()) {
                return;
            }
            var meta = rs.getMetaData();
            StringBuilder line = new StringBuilder("ĐỌC dòng");
            for (int i = 1; i <= meta.getColumnCount(); i++) {
                String name = meta.getColumnLabel(i);
                line.append(" | ").append(name).append('=').append(DebugFieldFormat.value(name, rs.getObject(i)));
            }
            DebugEntityBuffer.add(line.toString());
        } catch (SQLException | RuntimeException ignored) {
            // A debug line must not change the business call.
        }
    }

    private static void capture(String sql, Object[] args, Object result) {
        try {
            if (!DebugEntityBuffer.active() || skip(sql)) {
                return;
            }
            DebugEntityBuffer.add(DebugFieldFormat.sqlLine(sql, args, result));
        } catch (RuntimeException ignored) {
            // A debug line must not change the business call.
        }
    }

    private static boolean skip(String sql) {
        if (sql == null) {
            return true;
        }
        String lower = sql.toLowerCase(Locale.ROOT);
        return lower.contains("tblsystemlog") || lower.contains("tblusersession");
    }
}
