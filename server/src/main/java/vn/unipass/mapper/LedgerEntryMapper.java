package vn.unipass.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.unipass.domain.ledger.LedgerEntryRecord;
import vn.unipass.dto.response.wallet.LedgerEntryResponse;

@Mapper(componentModel = "spring")
public interface LedgerEntryMapper {

    // A statement line for the wallet's own owner; the source key (ride/order/payment id) is never exposed. Source: UNI-72 Q7.
    @Mapping(target = "ledgerEntryId", source = "ledgerEntryId")
    @Mapping(target = "businessDate", source = "businessDate")
    @Mapping(target = "postedAt", source = "postedAt")
    @Mapping(target = "entryType", source = "entryType")
    @Mapping(target = "direction", source = "direction")
    @Mapping(target = "amountVnd", source = "amountVnd")
    @Mapping(target = "balanceAfterVnd", source = "balanceAfterVnd")
    @Mapping(target = "cardKind", ignore = true)
    @Mapping(target = "summaryCode", ignore = true)
    @Mapping(target = "routeName", ignore = true)
    @Mapping(target = "boardingStopName", ignore = true)
    @Mapping(target = "alightingStopName", ignore = true)
    @Mapping(target = "heldVnd", ignore = true)
    @Mapping(target = "releasedVnd", ignore = true)
    @Mapping(target = "paidVnd", ignore = true)
    LedgerEntryResponse toResponse(LedgerEntryRecord record);
}
