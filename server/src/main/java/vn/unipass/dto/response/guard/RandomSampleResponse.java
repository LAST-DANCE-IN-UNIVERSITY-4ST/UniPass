package vn.unipass.dto.response.guard;

import java.time.OffsetDateTime;
import java.util.Map;

/** One random card waiting for a staff label, with the features it was scored on. Source: SPECS Q35. */
public record RandomSampleResponse(Long labelId, String fareMediumId, OffsetDateTime sampledAt, Map<String, Object> features) {
}
