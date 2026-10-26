package vn.unipass.service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Optional;
import java.util.UUID;
import vn.unipass.entity.UserAccount;
import vn.unipass.enums.SessionRevokeReason;

/**
 * Creates and deletes server-side sessions (Spring Session JDBC, tblUserSession).
 * Source: srs-01 UP-IAM-14, UP-IAM-23, UP-IAM-24, UP-IAM-25; docs/database/01-iam-rbac.md §4.4.
 */
public interface UserSessionService {

    void startSession(UserAccount account, HttpServletRequest request, HttpServletResponse response);

    Optional<UUID> endCurrentSession(HttpServletRequest request);

    int revokeAll(UUID userAccountId, SessionRevokeReason reason, String keepSessionId);
}
