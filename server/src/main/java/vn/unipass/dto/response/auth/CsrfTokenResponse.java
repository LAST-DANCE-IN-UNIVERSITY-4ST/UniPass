package vn.unipass.dto.response.auth;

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

    String headerName;
    String token;
}
