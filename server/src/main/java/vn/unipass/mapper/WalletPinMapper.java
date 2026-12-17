package vn.unipass.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.unipass.dto.response.wallet.WalletPinStatusResponse;
import vn.unipass.entity.WalletPin;

/** Entity to DTO for the wallet PIN status, never the hash (UNI-75 Q8). */
@Mapper(componentModel = "spring")
public interface WalletPinMapper {

    @Mapping(target = "pinSet", constant = "true")
    WalletPinStatusResponse toResponse(WalletPin pin);

    /** No row yet: never set, never locked. */
    default WalletPinStatusResponse notSetResponse() {
        return WalletPinStatusResponse.builder().pinSet(false).lockedUntil(null).build();
    }
}
