package vn.unipass.dto.request.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class LoginRequest {

    @Schema(description = "Login identifier of the account.", example = "passenger01", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Tên đăng nhập không được để trống")
    String username;

    @Schema(description = "Account password.", format = "password", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "Mật khẩu không được để trống")
    String password;
}
