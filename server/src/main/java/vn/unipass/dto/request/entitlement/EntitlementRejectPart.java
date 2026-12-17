package vn.unipass.dto.request.entitlement;

/**
 * One part of a concession application that staff judge on its own: the citizen ID, the proof paper, the face photo.
 * Source: UNI-97 SPECS §4.18 Q125.
 */
public enum EntitlementRejectPart {
    IDENTITY,
    PROOF,
    FACE
}
