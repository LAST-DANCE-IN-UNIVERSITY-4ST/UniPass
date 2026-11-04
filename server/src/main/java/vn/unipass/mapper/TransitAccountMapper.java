package vn.unipass.mapper;

import org.mapstruct.Mapper;
import vn.unipass.dto.response.wallet.TransitAccountResponse;
import vn.unipass.entity.TransitAccount;

@Mapper(componentModel = "spring")
public interface TransitAccountMapper {

    TransitAccountResponse toResponse(TransitAccount account);
}
