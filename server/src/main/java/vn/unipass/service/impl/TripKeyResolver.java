package vn.unipass.service.impl;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import vn.unipass.entity.MetroStationDeparture;
import vn.unipass.entity.MetroStationSnapshot;
import vn.unipass.entity.RouteVariant;
import vn.unipass.entity.Stop;
import vn.unipass.repository.MetroStationDepartureRepository;
import vn.unipass.repository.MetroStationSnapshotRepository;
import vn.unipass.service.calculator.TripKeyCalculator;

/**
 * Finds the trip key of a metro tap from the published train times at the boarding station. A stop code is
 * METRO_&lt;line&gt;_&lt;station slug&gt;; the variant direction OUT or IN is the timetable direction outbound or inbound.
 * Returns empty when no timetable applies (the minutes window then decides, UNI-90 T3). Source: UNI-90 Q1, T3.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TripKeyResolver {

    private static final ZoneId HANOI = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String METRO_PREFIX = "METRO_";

    MetroStationSnapshotRepository metroStationSnapshotRepository;
    MetroStationDepartureRepository metroStationDepartureRepository;

    // The metro trip of a tap at a station: the latest published departure not later than the tap. Source: UNI-90 Q1, T3.
    public Optional<String> metroTripKey(Stop boardingStop, RouteVariant variant, OffsetDateTime tappedAt) {
        String code = boardingStop.getStopCode();
        if (code == null || !code.startsWith(METRO_PREFIX)) {
            return Optional.empty();
        }
        String rest = code.substring(METRO_PREFIX.length());
        int cut = rest.indexOf('_');
        if (cut < 0) {
            return Optional.empty();
        }
        String line = rest.substring(0, cut);
        String slug = rest.substring(cut + 1);
        Optional<MetroStationSnapshot> station = metroStationSnapshotRepository.findByLineCodeAndSlug(line, slug);
        if (station.isEmpty()) {
            log.warn("[TripKeyResolver.metroTripKey] No timetable station for line {} slug {}", line, slug);
            return Optional.empty();
        }
        OffsetDateTime local = tappedAt.atZoneSameInstant(HANOI).toOffsetDateTime();
        LocalDate day = local.toLocalDate();
        String direction = "OUT".equalsIgnoreCase(variant.getDirectionCode()) ? "outbound" : "inbound";
        List<LocalTime> times = metroStationDepartureRepository
                .findByStationAndDayType(station.get().getMetroStationSnapshotId(), TripKeyCalculator.dayType(day)).stream()
                .filter(d -> direction.equals(d.getDirectionCode()))
                .map(MetroStationDeparture::getDepartTime)
                .toList();
        return TripKeyCalculator.scheduledDeparture(local.toLocalTime(), times)
                .map(departure -> TripKeyCalculator.metroTripKey(line, direction, departure));
    }
}
