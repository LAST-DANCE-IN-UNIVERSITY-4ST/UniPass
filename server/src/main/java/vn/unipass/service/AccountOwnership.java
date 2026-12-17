package vn.unipass.service;

import java.util.UUID;

/**
 * Who owns a transit account. A small interface of module Thu; the real answer comes from the passenger profile of module Đo.
 * Source: docs/specs/architecture/03-giao-dien-module.md (AuthZ); UNI-26 spec 1.7, Q2 (a).
 */
public interface AccountOwnership {

    /** True when the logged-in user is the passenger who owns the transit account. */
    boolean isOwner(UUID userAccountId, UUID transitAccountId);
}
