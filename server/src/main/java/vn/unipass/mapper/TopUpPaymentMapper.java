package vn.unipass.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.unipass.dto.response.wallet.TopUpRequestResponse;
import vn.unipass.dto.response.wallet.TopUpReturnResponse;
import vn.unipass.entity.Payment;

@Mapper(componentModel = "spring")
public interface TopUpPaymentMapper {

    // A payment line as a top-up request: provider fields stay internal; expiry and the signed URL are set by the service.
    @Mapping(target = "paymentUrl", ignore = true)
    @Mapping(target = "zpTransToken", ignore = true)
    @Mapping(target = "appId", ignore = true)
    @Mapping(target = "appTransId", ignore = true)
    @Mapping(target = "expiresAt", ignore = true)
    @Mapping(target = "sandbox", ignore = true)
    TopUpRequestResponse toResponse(Payment payment);

    // The public return view: status, amount and the order code only. Expiry and the sandbox flag are set by the service.
    @Mapping(target = "appTransId", source = "providerTxnId")
    @Mapping(target = "expiresAt", ignore = true)
    @Mapping(target = "sandbox", ignore = true)
    TopUpReturnResponse toReturnResponse(Payment payment);
}
