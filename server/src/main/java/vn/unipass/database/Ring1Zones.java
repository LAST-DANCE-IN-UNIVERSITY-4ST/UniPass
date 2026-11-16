package vn.unipass.database;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;

/**
 * Tells whether a point lies inside Ring 1: the 9 wards of NQ 57/2025/NQ-HĐND Điều 3 khoản 6. The boundaries come from
 * seed/hanoi-ring1-wards.json (built from OpenStreetMap by scripts/build-ring1-wards.mjs). When that file is absent every point
 * is OUTSIDE and the log says so, so no ride is waived on a guess. Source: .vibe/UNI-90/SPECS.md R2.
 */
@Slf4j
public final class Ring1Zones {

    private static final String FILE = "seed/hanoi-ring1-wards.json";

    private final List<double[][]> rings = new ArrayList<>();

    private Ring1Zones() {}

    /** Loads the boundary file; an absent or unreadable file gives a zone set that holds no point. */
    public static Ring1Zones load(ObjectMapper mapper) {
        Ring1Zones zones = new Ring1Zones();
        ClassPathResource resource = new ClassPathResource(FILE);
        if (!resource.exists()) {
            log.warn("[Ring1Zones.load] {} is missing: every stop is OUTSIDE until the boundaries are built (UNI-90 GAP-02)", FILE);
            return zones;
        }
        try (InputStream in = resource.getInputStream()) {
            JsonNode root = mapper.readTree(in);
            for (JsonNode ward : root.path("wards")) {
                for (JsonNode ring : ward.path("rings")) {
                    double[][] points = new double[ring.size()][2];
                    for (int i = 0; i < ring.size(); i++) {
                        points[i][0] = ring.get(i).get(0).asDouble();
                        points[i][1] = ring.get(i).get(1).asDouble();
                    }
                    zones.rings.add(points);
                }
            }
        } catch (IOException ex) {
            log.warn("[Ring1Zones.load] Cannot read {}: {}", FILE, ex.getMessage());
            zones.rings.clear();
        }
        return zones;
    }

    /** RING1 when the point is inside any ward ring (ray casting on latitude, longitude), otherwise OUTSIDE. */
    public String zoneOf(double latitude, double longitude) {
        for (double[][] ring : rings) {
            if (inside(ring, latitude, longitude)) {
                return "RING1";
            }
        }
        return "OUTSIDE";
    }

    private static boolean inside(double[][] ring, double lat, double lon) {
        boolean in = false;
        for (int i = 0, j = ring.length - 1; i < ring.length; j = i++) {
            double latI = ring[i][0];
            double lonI = ring[i][1];
            double latJ = ring[j][0];
            double lonJ = ring[j][1];
            boolean crosses = (lonI > lon) != (lonJ > lon) && lat < (latJ - latI) * (lon - lonI) / (lonJ - lonI) + latI;
            if (crosses) {
                in = !in;
            }
        }
        return in;
    }
}
