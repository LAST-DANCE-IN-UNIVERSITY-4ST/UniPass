package vn.unipass.dto.response.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

/** The CSRF header name and token the web app sends back on state-changing calls (srs-01 UP-IAM-14, UNI-13 Q73). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CsrfTokenResponse {

    @Schema(description = "Header that carries the token on POST, PUT, PATCH and DELETE calls.", example = "X-XSRF-TOKEN")
    String headerName;
    @Schema(description = "Raw CSRF token. The XSRF-TOKEN cookie carries the same value.")
    String token;
}
