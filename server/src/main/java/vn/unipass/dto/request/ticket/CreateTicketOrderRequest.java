package vn.unipass.dto.request.ticket;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;

/** The request to place an order: the buyer's transit account and 1 to 3 lines, each product at most once (UNI-30 Q5). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CreateTicketOrderRequest {

    @Schema(description = "Transit account that pays for the tickets and will hold them. Must belong to the caller.")
    @NotNull(message = "Tài khoản đi lại là bắt buộc")
    UUID transitAccountId;

    @Schema(description = "Lines of the order: 1 to 3, each product at most once.")
    @NotNull(message = "Danh sách dòng là bắt buộc")
    @Size(min = 1, max = 3, message = "Một đơn có từ 1 đến 3 dòng")
    @Valid
    List<TicketOrderLineRequest> lines;

    /** True when no product appears in two lines. Source: UNI-30 Q5 ("mỗi sản phẩm một dòng"). */
    @JsonIgnore
    @AssertTrue(message = "Mỗi sản phẩm chỉ được có một dòng trong đơn")
    public boolean isProductsDistinct() {
        if (lines == null) {
            return true;
        }
        long distinct = lines.stream().map(TicketOrderLineRequest::getProductCode).distinct().count();
        return distinct == lines.size();
    }
}
