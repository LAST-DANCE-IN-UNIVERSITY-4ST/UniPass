package vn.unipass.dto.response.timetable;

import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "Published trains at one station for one day type")
public class MetroStationTimetableResponse {

    @Schema(example = "2A")
    String lineCode;

    @Schema(example = "Cát Linh – Hà Đông")
    String lineName;

    @Schema(example = "thuong-dinh")
    String stationSlug;

    @Schema(example = "Thượng Đình")
    String stationName;

    @Schema(example = "Đường Nguyễn Trãi, phường Thanh Xuân, Hà Nội")
    String address;

    @Schema(example = "05:30")
    String hoursStart;

    @Schema(example = "22:00")
    String hoursEnd;

    @Schema(example = "10 phút/chuyến")
    String frequencyText;

    @Schema(example = "weekday")
    String dayType;

    Boolean hasParking;

    Boolean hasElevator;

    Boolean hasWc;

    Boolean hasWifi;

    String sourceUrl;

    List<MetroDepartureResponse> departures;
}
