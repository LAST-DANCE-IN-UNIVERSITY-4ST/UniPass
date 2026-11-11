package vn.unipass.dto.response.timetable;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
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
@Schema(description = "Published operating window of one bus route. Times are at the two terminals only.")
public class TimetableRouteResponse {

    @Schema(example = "01")
    String routeCode;

    @Schema(example = "BX Gia Lâm – Yên Nghĩa")
    String routeName;

    @Schema(example = "BX Gia Lâm")
    String terminalAName;

    @Schema(example = "Yên Nghĩa")
    String terminalBName;

    @Schema(description = "WGS84 latitude of terminal A. Display only, not a fare stop.", example = "21.048541")
    Double terminalALatitude;

    @Schema(description = "WGS84 longitude of terminal A. Display only, not a fare stop.", example = "105.878978")
    Double terminalALongitude;

    @Schema(description = "WGS84 latitude of terminal B. Display only, not a fare stop.", example = "20.949605")
    Double terminalBLatitude;

    @Schema(description = "WGS84 longitude of terminal B. Display only, not a fare stop.", example = "105.747615")
    Double terminalBLongitude;

    @Schema(description = "Published headway bands in minutes, when the notice states them", example = "11-15-20")
    String headwayMinutes;

    @Schema(example = "05:00")
    String terminalAFirst;

    @Schema(example = "21:05")
    String terminalALast;

    @Schema(example = "05:00")
    String terminalBFirst;

    @Schema(example = "21:00")
    String terminalBLast;

    @Schema(example = "148")
    Integer tripsPerDay;

    @Schema(example = "14")
    Integer vehicleCount;

    @Schema(example = "2026-09-01")
    LocalDate effectiveFrom;

    @Schema(example = "2026-08-25")
    LocalDate publishedOn;

    @Schema(example = "2048/TB-TCT")
    String noticeNumber;

    @Schema(example = "https://transerco.com.vn/vi/tin-buyt/transerco-thong-bao-dieu-chinh-bieu-do-chay-xe-7-tuyen-buyt-tu-ngay-0192026.html")
    String sourceUrl;
}
