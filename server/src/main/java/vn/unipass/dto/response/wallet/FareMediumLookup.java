package vn.unipass.dto.response.wallet;

import java.util.UUID;
import vn.unipass.enums.MediumType;

/** Answer of the FareMedium interface to module Đo: whose card a QR is. Java only, no HTTP (03-giao-dien-module.md). */
public record FareMediumLookup(UUID fareMediumId, UUID transitAccountId, MediumType mediumType) {
}
