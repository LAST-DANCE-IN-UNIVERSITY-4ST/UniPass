-- One verified address per factor type across all accounts, so two concurrent sign-ups or links cannot both own it.
-- Source: .vibe/UNI-13/SPECS.md §4.12 (B46, Q-A45, Q-A56); docs/database/01-iam-rbac.md (tblMfaFactor).
-- Destination is already normalized by the API (email lower case, phone E.164). Unverified rows may repeat.
create unique index UX_tblMfaFactor_VerifiedDestination on tblMfaFactor (FactorType, Destination) where IsVerified;
