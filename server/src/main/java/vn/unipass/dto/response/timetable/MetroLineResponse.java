package vn.unipass.dto.response.timetable;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "One metro line whose station clocks were copied from metrohanoi.vn")
public class MetroLineResponse {

    @Schema(example = "2A")
    String lineCode;

    @Schema(example = "Cát Linh – Hà Đông")
    String lineName;

    @Schema(example = "05:15 - 22:30")
    String operatingHoursText;

    @Schema(example = "active")
    String status;

    @Schema(example = "2026-11-11")
    LocalDate fetchedOn;

    @Schema(example = "https://metrohanoi.vn/")
    String sourceUrl;

    List<MetroStationSummaryResponse> stations;
}
