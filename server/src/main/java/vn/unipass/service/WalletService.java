package vn.unipass.service;

import java.util.UUID;
import vn.unipass.dto.request.wallet.TopUpRequest;
import vn.unipass.dto.response.wallet.WalletBalanceResponse;

public interface WalletService {

    WalletBalanceResponse getBalance(UUID transitAccountId);

    WalletBalanceResponse topUp(UUID transitAccountId, TopUpRequest request);
}
