package vn.unipass.clearing.application.port;

import java.util.UUID;

/** Produces new UUIDv7 ids in the application. Source: docs/database/01-iam-rbac.md §3, SPECS P15. */
public interface IdGenerator {

    /** Returns a fresh time-ordered id. Source: P15. */
    UUID next();
}
