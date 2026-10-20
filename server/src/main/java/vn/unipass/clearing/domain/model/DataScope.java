package vn.unipass.clearing.domain.model;

/** Default row filter of a role. Source: docs/database/01-iam-rbac.md §4.6, §6 step 3. */
public enum DataScope {
    ALL,
    OWN_ORGANIZATION,
    OWN_RECORDS
}
