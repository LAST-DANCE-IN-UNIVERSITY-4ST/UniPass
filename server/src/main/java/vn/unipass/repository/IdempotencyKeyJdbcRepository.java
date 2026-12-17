package vn.unipass.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.unipass.enums.IdempotencyStatus;

/**
 * Reads and writes tblIdempotencyKey. Every statement runs in the caller's transaction, so the key and the business write
 * commit or roll back together. Source: docs/database/11-system-audit.md §4.3; V12; UNI-29 Q3, Q5, Q6.
 */
@Repository
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class IdempotencyKeyJdbcRepository {

    JdbcTemplate jdbcTemplate;

    /** One stored row. {@code responseBody} is the JSON text of the first answer, null until the command finishes. */
    public record StoredKey(String idempotencyKey, UUID userAccountId, String requestHash, Integer responseCode,
            String responseBody, IdempotencyStatus status, OffsetDateTime createdAt, OffsetDateTime expiresAt) {}

    /**
     * Takes the PostgreSQL advisory lock of this key until the transaction ends, without waiting. False means another
     * transaction holds it, so the command is already running (UNI-29 D1, Q3). Must run inside a transaction.
     */
    public boolean tryLock(String idempotencyKey) {
        Boolean locked = jdbcTemplate.queryForObject("select pg_try_advisory_xact_lock(hashtextextended(?, 0))", Boolean.class,
                idempotencyKey);
        return Boolean.TRUE.equals(locked);
    }

    /** The row of this key, whatever its status or age; the caller decides whether it still counts. */
    public Optional<StoredKey> find(String idempotencyKey) {
        List<StoredKey> rows = jdbcTemplate.query(
                "select IdempotencyKey, UserAccountId, RequestHash, ResponseCode, ResponseBody::text as ResponseBodyText, Status, "
                        + "CreatedAt, ExpiresAt from tblIdempotencyKey where IdempotencyKey = ?",
                (rs, rowNum) -> toStoredKey(rs), idempotencyKey);
        return rows.stream().findFirst();
    }

    /** Drops any older row of this key (expired or failed) and adds a fresh IN_PROGRESS row (UNI-29 D3). */
    public void replaceWithInProgress(String idempotencyKey, UUID userAccountId, String requestHash, OffsetDateTime createdAt,
            OffsetDateTime expiresAt) {
        jdbcTemplate.update("delete from tblIdempotencyKey where IdempotencyKey = ?", idempotencyKey);
        jdbcTemplate.update("insert into tblIdempotencyKey (IdempotencyKey, UserAccountId, RequestHash, Status, CreatedAt, ExpiresAt) "
                + "values (?, cast(? as uuid), ?, 'IN_PROGRESS', ?, ?)",
                idempotencyKey, userAccountId == null ? null : userAccountId.toString(), requestHash, createdAt, expiresAt);
    }

    /** Marks the key COMPLETED and stores the first answer so a repeat can return it. */
    public void complete(String idempotencyKey, int responseCode, String responseBodyJson) {
        jdbcTemplate.update("update tblIdempotencyKey set Status = 'COMPLETED', ResponseCode = ?, ResponseBody = cast(? as jsonb) "
                + "where IdempotencyKey = ?", responseCode, responseBodyJson, idempotencyKey);
    }

    // Maps one row of the select in find.
    private StoredKey toStoredKey(ResultSet rs) throws SQLException {
        int code = rs.getInt("ResponseCode");
        Integer responseCode = rs.wasNull() ? null : code;
        return new StoredKey(rs.getString("IdempotencyKey"), rs.getObject("UserAccountId", UUID.class), rs.getString("RequestHash"),
                responseCode, rs.getString("ResponseBodyText"), IdempotencyStatus.valueOf(rs.getString("Status")),
                rs.getObject("CreatedAt", OffsetDateTime.class), rs.getObject("ExpiresAt", OffsetDateTime.class));
    }
}
