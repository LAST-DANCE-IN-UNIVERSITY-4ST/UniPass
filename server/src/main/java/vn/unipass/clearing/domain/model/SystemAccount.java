package vn.unipass.clearing.domain.model;

import java.util.UUID;

/** The seeded SYSTEM account that jobs and self-service grants are recorded under. Source: docs/database/01-iam-rbac.md §3, srs-01 UP-IAM-06. */
public final class SystemAccount {

    public static final UUID ID = UUID.fromString("00000000-0000-7000-8000-000000000001");

    private SystemAccount() {
    }
}
