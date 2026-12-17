package vn.unipass.mapper;

import org.mapstruct.Mapper;
import vn.unipass.dto.response.wallet.FareMediumResponse;
import vn.unipass.entity.FareMedium;

@Mapper(componentModel = "spring")
public interface FareMediumMapper {

    // A fare medium (card or QR) as the API shows it; the token itself is never copied, only its last four characters.
    FareMediumResponse toResponse(FareMedium medium);
}
