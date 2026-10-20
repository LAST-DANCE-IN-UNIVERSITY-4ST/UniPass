package vn.unipass.clearing.application.port;

import java.util.Optional;
import java.util.UUID;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.UserAccount;

/** Reads and writes login accounts. Source: docs/database/01-iam-rbac.md §4.1. */
public interface UserAccountStore {

    /** Finds an account by its sign-in identifier, ignoring letter case. Source: 01 §4.1 (citext, UX). */
    Optional<UserAccount> findByLoginIdentifier(String loginIdentifier);

    /** Finds an account by id. Source: 01 §3. */
    Optional<UserAccount> findById(UUID id);

    /** Inserts or updates the account. Source: 01 §4.1. */
    void save(UserAccount account, AuditStamp stamp);
}
