package vn.unipass.domain.clearing;

/** An organization that gets a statement in every run version (IsSettlementParty). Source: srs-08 UP-CLR-25, Q87. */
public record SettlementParty(int organizationId, String organizationCode) {
}
