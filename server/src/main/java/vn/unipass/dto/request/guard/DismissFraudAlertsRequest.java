package vn.unipass.dto.request.guard;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

/** Close many alerts at once as DISMISSED (no label is made). Source: SPECS Q20 (a). */
@Getter
@Setter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DismissFraudAlertsRequest {

    @Schema(description = "Ids of the alerts to dismiss, at most 200.")
    @NotEmpty
    @Size(max = 200)
    List<UUID> alertIds;
}
