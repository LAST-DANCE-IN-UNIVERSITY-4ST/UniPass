package vn.unipass.dto.request.clearing;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ConfirmStatementRequest {

    @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
    @Schema(description = "Optional comment from the operator accountant.", example = "Số liệu khớp với hệ thống nội bộ")
    String comment;
}

