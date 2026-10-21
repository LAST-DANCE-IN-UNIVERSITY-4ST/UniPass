package vn.unipass.mapper;

import org.mapstruct.Mapper;
import vn.unipass.dto.response.auth.UserResponse;
import vn.unipass.entity.UserAccount;

@Mapper(componentModel = "spring")
public interface UserMapper {

    UserResponse toUserResponse(UserAccount userAccount);
}
