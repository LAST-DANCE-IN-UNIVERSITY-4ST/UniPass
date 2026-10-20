package vn.unipass.clearing.adapter.web.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.UUID;

/** Body of GET /auth/me: account, kind, effective roles, and the staff organization when there is one. Source: SPECS B36, docs/specs/architecture/03-giao-dien-module.md §2. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CurrentUserResponse(UUID accountId, String userType, List<String> roles, Integer organizationId) {
}
