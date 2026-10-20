package vn.unipass.clearing.application.port;

import java.util.Optional;
import java.util.UUID;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.FactorType;
import vn.unipass.clearing.domain.model.MfaFactor;

/** Reads and writes verification factors, one per account and kind. Source: docs/database/01-iam-rbac.md §4.5, SPECS P16. */
public interface MfaFactorStore {

    /** Finds the account's factor of this kind. Source: P16. */
    Optional<MfaFactor> find(UUID userAccountId, FactorType factorType);

    /** Finds a verified factor of this kind sent to this address, for sign-in by a linked contact and the in-use check. Source: SPECS Q-A45, Q-A46. */
    Optional<MfaFactor> findVerifiedByDestination(FactorType factorType, String destination);

    /** Inserts or updates the factor. Source: 01 §4.5. */
    void save(MfaFactor factor, AuditStamp stamp);
}
