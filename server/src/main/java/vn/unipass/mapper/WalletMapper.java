package vn.unipass.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.unipass.dto.response.wallet.WalletBalanceResponse;
import vn.unipass.entity.AccountBalance;

@Mapper(componentModel = "spring")
public interface WalletMapper {

    // A wallet balance and, after a top-up, the ledger line it wrote (UNI-26 wallet response).
    @Mapping(target = "transitAccountId", source = "balance.transitAccountId")
    @Mapping(target = "balanceVnd", source = "balance.balanceVnd")
    @Mapping(target = "overdraftLimitVnd", source = "balance.overdraftLimitVnd")
    @Mapping(target = "updatedAt", source = "balance.updatedAt")
    @Mapping(target = "ledgerEntryId", source = "ledgerEntryId")
    @Mapping(target = "openHoldVnd", ignore = true)
    @Mapping(target = "postedAmountVnd", ignore = true)
    @Mapping(target = "payerName", ignore = true)
    @Mapping(target = "receiptEmail", ignore = true)
    @Mapping(target = "receiptEmailed", ignore = true)
    @Mapping(target = "topUpChannel", ignore = true)
    WalletBalanceResponse toBalanceResponse(AccountBalance balance, Long ledgerEntryId);
}
