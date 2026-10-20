package vn.unipass.clearing.api;

import java.util.OptionalInt;

/**
 * Permission checks for every module: who is signed in, whether they hold a permission, and which organization limits their data.
 * Source: docs/specs/architecture/03-giao-dien-module.md §2, srs-01 UP-IAM-04, UP-IAM-05, UP-IAM-09.
 */
public interface AuthZ {

    /** Returns the signed-in user; fails when nobody is signed in. Source: 03-giao-dien-module.md §2. */
    AuthenticatedUser currentUser();

    /** Tells whether an effective role of the signed-in user grants the permission. Source: UP-IAM-04, UP-IAM-09. */
    boolean hasPermission(String permissionCode);

    /** Fails with a permission error unless the signed-in user holds the permission. Source: UP-IAM-04. */
    void requirePermission(String permissionCode);

    /**
     * Organization filter for the permission: empty when a role granting it has DataScope ALL, the staff organization
     * when it is granted only through OWN_ORGANIZATION roles. Source: UP-IAM-05, Q34, docs/database/01-iam-rbac.md §6 step 3.
     */
    OptionalInt organizationScope(String permissionCode);
}
