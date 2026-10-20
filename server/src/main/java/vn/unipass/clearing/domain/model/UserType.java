package vn.unipass.clearing.domain.model;

/** Kind of login account. Source: srs-01 UP-IAM-01, docs/database/01-iam-rbac.md §4.1. */
public enum UserType {
    STAFF,
    PASSENGER,
    SERVICE
}
