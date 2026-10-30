package vn.unipass.dto.request.ticket;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import lombok.experimental.FieldDefaults;

/** One requested line: a product and how many. One ticket per line for now (UNI-30 Q5); the service itself accepts any quantity. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TicketOrderLineRequest {

    @Schema(description = "Code of the ticket product, for example MULTI_MONTH.", example = "MULTI_MONTH")
    @NotBlank(message = "Mã sản phẩm vé là bắt buộc")
    @Size(max = 40, message = "Mã sản phẩm vé tối đa 40 ký tự")
    String productCode;

    @Schema(description = "Number of tickets in this line. Only 1 is accepted for now.", example = "1")
    @NotNull(message = "Số lượng là bắt buộc")
    @Min(value = 1, message = "Số lượng phải từ 1")
    @Max(value = 1, message = "Mỗi dòng chỉ được mua 1 vé")
    Integer quantity;
}
