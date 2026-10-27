package vn.unipass.database;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.constant.NetworkSeedConstants;
import vn.unipass.entity.AfcDevice;
import vn.unipass.entity.Organization;
import vn.unipass.entity.Route;
import vn.unipass.entity.RouteVariant;
import vn.unipass.entity.RouteVariantStop;
import vn.unipass.entity.Stop;
import vn.unipass.entity.UserAccount;
import vn.unipass.enums.DeviceStatus;
import vn.unipass.enums.DeviceType;
import vn.unipass.enums.DirectionCode;
import vn.unipass.enums.OrganizationType;
import vn.unipass.enums.RouteStatus;
import vn.unipass.enums.StopStatus;
import vn.unipass.enums.UserAccountStatus;
import vn.unipass.enums.UserType;
import vn.unipass.enums.ZoneCode;
import vn.unipass.repository.AfcDeviceRepository;
import vn.unipass.repository.OrganizationRepository;
import vn.unipass.repository.RouteRepository;
import vn.unipass.repository.RouteVariantRepository;
import vn.unipass.repository.RouteVariantStopRepository;
import vn.unipass.repository.StopRepository;
import vn.unipass.repository.UserAccountRepository;

/**
 * Seeds SYSTEM (if missing) and the UNI-15 demo network. SPECS Q-SYS, Q58, Q-SEED2, Q-DEV2.
 */
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class DataSeeder implements CommandLineRunner {

    UserAccountRepository userAccountRepository;
    OrganizationRepository organizationRepository;
    RouteRepository routeRepository;
    RouteVariantRepository routeVariantRepository;
    StopRepository stopRepository;
    RouteVariantStopRepository routeVariantStopRepository;
    AfcDeviceRepository afcDeviceRepository;

    @Override
    @Transactional
    public void run(String... args) {
        UUID systemId = ensureSystemUser();
        seedOrganizations(systemId);
        seedStops(systemId);
        seedRoutesAndVariants(systemId);
        seedDevices(systemId);
        log.info("UniPass DataSeeder finished network catalog seed.");
    }

    /** Idempotent SYSTEM account. Answer Q-SYS; docs/database/01 §3. */
    private UUID ensureSystemUser() {
        return userAccountRepository.findById(NetworkSeedConstants.SYSTEM_USER_ID)
                .map(UserAccount::getUserAccountId)
                .orElseGet(() -> {
                    UserAccount system = UserAccount.builder()
                            .userAccountId(NetworkSeedConstants.SYSTEM_USER_ID)
                            .userType(UserType.SERVICE)
                            .loginIdentifier(NetworkSeedConstants.SYSTEM_LOGIN)
                            .passwordHash(null)
                            .status(UserAccountStatus.ACTIVE)
                            .failedLoginCount((short) 0)
                            .mustChangePassword(false)
                            .createdBy(NetworkSeedConstants.SYSTEM_USER_ID)
                            .updatedBy(NetworkSeedConstants.SYSTEM_USER_ID)
                            .build();
                    userAccountRepository.save(system);
                    log.info("Seeded SYSTEM user {}", NetworkSeedConstants.SYSTEM_USER_ID);
                    return NetworkSeedConstants.SYSTEM_USER_ID;
                });
    }

    private void seedOrganizations(UUID systemId) {
        ensureOrg(NetworkSeedConstants.ORG_FMC, "Trung tâm Quản lý và Điều hành giao thông",
                OrganizationType.CLEARING_CENTER, false, systemId);
        ensureOrg(NetworkSeedConstants.ORG_SOXD, "Sở Xây dựng", OrganizationType.REGULATOR, false, systemId);
        ensureOrg(NetworkSeedConstants.ORG_STC, "Sở Tài chính", OrganizationType.FINANCE_AUTHORITY, false, systemId);
        ensureOrg(NetworkSeedConstants.ORG_TRANSERCO, "Transerco", OrganizationType.BUS_OPERATOR, true, systemId);
        ensureOrg(NetworkSeedConstants.ORG_METRO_HN, "Đơn vị vận hành đường sắt đô thị (Metro)",
                OrganizationType.METRO_OPERATOR, true, systemId);
    }

    private void ensureOrg(String code, String name, OrganizationType type, boolean settlement, UUID systemId) {
        if (organizationRepository.existsByOrganizationCode(code)) {
            return;
        }
        organizationRepository.save(Organization.builder()
                .organizationCode(code)
                .organizationName(name)
                .organizationType(type)
                .isSettlementParty(settlement)
                .isActive(true)
                .createdBy(systemId)
                .updatedBy(systemId)
                .build());
    }

    private void seedStops(UUID systemId) {
        // Metro 2A — names from can-cu-qd-3316 [4]; cum / zone from Q-SEED2.
        ensureStop("M2A_01", "Cát Linh", ZoneCode.RING1, systemId);
        ensureStop("M2A_02", "La Thành", ZoneCode.RING1, systemId);
        ensureStop("M2A_03", "Thái Hà", ZoneCode.RING1, systemId);
        ensureStop("M2A_04", "Láng", ZoneCode.OUTSIDE, systemId);
        ensureStop("M2A_05", "Thượng Đình", ZoneCode.OUTSIDE, systemId);
        ensureStop("M2A_06", "Vành Đai 3", ZoneCode.OUTSIDE, systemId);
        ensureStop("M2A_07", "Phùng Khoang", ZoneCode.OUTSIDE, systemId);
        ensureStop("M2A_08", "Văn Quán", ZoneCode.OUTSIDE, systemId);
        ensureStop("M2A_09", "Hà Đông", ZoneCode.OUTSIDE, systemId);
        ensureStop("M2A_10", "La Khê", ZoneCode.OUTSIDE, systemId);
        ensureStop("M2A_11", "Văn Khê", ZoneCode.OUTSIDE, systemId);
        ensureStop("M2A_12", "Yên Nghĩa", ZoneCode.OUTSIDE, systemId);
        // Bus BUS_01 — Q-SEED2.
        ensureStop("BUS01_01", "Cửa Nam", ZoneCode.RING1, systemId);
        ensureStop("BUS01_02", "Hàng Bông", ZoneCode.RING1, systemId);
        ensureStop("BUS01_03", "Kim Mã", ZoneCode.OUTSIDE, systemId);
        ensureStop("BUS01_04", "Ngọc Khánh", ZoneCode.OUTSIDE, systemId);
        ensureStop("BUS01_05", "Giảng Võ", ZoneCode.OUTSIDE, systemId);
        ensureStop("BUS01_06", "Láng Hạ", ZoneCode.OUTSIDE, systemId);
    }

    private void ensureStop(String code, String name, ZoneCode zone, UUID systemId) {
        if (stopRepository.existsByStopCode(code)) {
            return;
        }
        stopRepository.save(Stop.builder()
                .stopCode(code)
                .stopName(name)
                .zoneCode(zone)
                .status(StopStatus.ACTIVE)
                .createdBy(systemId)
                .updatedBy(systemId)
                .build());
    }

    private void seedRoutesAndVariants(UUID systemId) {
        Integer transercoId = organizationRepository.findByOrganizationCode(NetworkSeedConstants.ORG_TRANSERCO)
                .orElseThrow()
                .getOrganizationId();
        Integer metroId = organizationRepository.findByOrganizationCode(NetworkSeedConstants.ORG_METRO_HN)
                .orElseThrow()
                .getOrganizationId();

        Route bus = ensureRoute(NetworkSeedConstants.ROUTE_BUS_01, "Tuyến buýt demo BUS_01",
                NetworkSeedConstants.MODE_BUS, transercoId, true, systemId);
        Route metro = ensureRoute(NetworkSeedConstants.ROUTE_METRO_2A, "Metro Cát Linh – Hà Đông",
                NetworkSeedConstants.MODE_METRO, metroId, false, systemId);

        RouteVariant busVariant = ensureVariant(bus.getRouteId(), 12_000, systemId);
        RouteVariant metroVariant = ensureVariant(metro.getRouteId(), 12_500, systemId);

        List<StopCum> busStops = List.of(
                new StopCum("BUS01_01", (short) 1, 0),
                new StopCum("BUS01_02", (short) 2, 1_000),
                new StopCum("BUS01_03", (short) 3, 3_000),
                new StopCum("BUS01_04", (short) 4, 6_000),
                new StopCum("BUS01_05", (short) 5, 9_000),
                new StopCum("BUS01_06", (short) 6, 12_000));
        List<StopCum> metroStops = List.of(
                new StopCum("M2A_01", (short) 1, 0),
                new StopCum("M2A_02", (short) 2, 700),
                new StopCum("M2A_03", (short) 3, 1_880),
                new StopCum("M2A_04", (short) 4, 3_060),
                new StopCum("M2A_05", (short) 5, 4_240),
                new StopCum("M2A_06", (short) 6, 5_420),
                new StopCum("M2A_07", (short) 7, 6_600),
                new StopCum("M2A_08", (short) 8, 7_780),
                new StopCum("M2A_09", (short) 9, 8_960),
                new StopCum("M2A_10", (short) 10, 10_140),
                new StopCum("M2A_11", (short) 11, 11_320),
                new StopCum("M2A_12", (short) 12, 12_500));

        attachStops(busVariant.getRouteVariantId(), busStops, systemId);
        attachStops(metroVariant.getRouteVariantId(), metroStops, systemId);
    }

    private Route ensureRoute(String code, String name, short modeId, Integer orgId, boolean subsidized, UUID systemId) {
        return routeRepository.findByRouteCode(code).orElseGet(() -> routeRepository.save(Route.builder()
                .routeCode(code)
                .routeName(name)
                .modeId(modeId)
                .organizationId(orgId)
                .isSubsidized(subsidized)
                .status(RouteStatus.ACTIVE)
                .createdBy(systemId)
                .updatedBy(systemId)
                .build()));
    }

    private RouteVariant ensureVariant(Integer routeId, int totalDistanceM, UUID systemId) {
        return routeVariantRepository
                .findByRouteIdAndDirectionCodeAndVersion(routeId, DirectionCode.OUT, (short) 1)
                .orElseGet(() -> routeVariantRepository.save(RouteVariant.builder()
                        .routeId(routeId)
                        .directionCode(DirectionCode.OUT)
                        .version((short) 1)
                        .totalDistanceM(totalDistanceM)
                        .validFrom(LocalDate.of(2026, 1, 1))
                        .createdBy(systemId)
                        .updatedBy(systemId)
                        .build()));
    }

    private void attachStops(Integer variantId, List<StopCum> stops, UUID systemId) {
        for (StopCum row : stops) {
            if (routeVariantStopRepository.existsByRouteVariantIdAndSeqNo(variantId, row.seqNo())) {
                continue;
            }
            Integer stopId = stopRepository.findByStopCode(row.stopCode()).orElseThrow().getStopId();
            routeVariantStopRepository.save(RouteVariantStop.builder()
                    .routeVariantId(variantId)
                    .seqNo(row.seqNo())
                    .stopId(stopId)
                    .cumulativeDistanceM(row.cumM())
                    .createdBy(systemId)
                    .updatedBy(systemId)
                    .build());
        }
    }

    private void seedDevices(UUID systemId) {
        Integer metroOrg = organizationRepository.findByOrganizationCode(NetworkSeedConstants.ORG_METRO_HN)
                .orElseThrow()
                .getOrganizationId();
        Integer busOrg = organizationRepository.findByOrganizationCode(NetworkSeedConstants.ORG_TRANSERCO)
                .orElseThrow()
                .getOrganizationId();
        Integer m2a01 = stopRepository.findByStopCode("M2A_01").orElseThrow().getStopId();
        Integer m2a12 = stopRepository.findByStopCode("M2A_12").orElseThrow().getStopId();
        Integer bus01 = stopRepository.findByStopCode("BUS01_01").orElseThrow().getStopId();

        ensureDevice(NetworkSeedConstants.DEVICE_GATE_M2A_01, DeviceType.GATE, metroOrg, m2a01, systemId);
        ensureDevice(NetworkSeedConstants.DEVICE_GATE_M2A_12, DeviceType.GATE, metroOrg, m2a12, systemId);
        ensureDevice(NetworkSeedConstants.DEVICE_BUS_VAL_01, DeviceType.BUS_VALIDATOR, busOrg, bus01, systemId);
        ensureDevice(NetworkSeedConstants.DEVICE_GATE_DEMO, DeviceType.GATE, metroOrg, m2a01, systemId);
    }

    private void ensureDevice(String serial, DeviceType type, Integer orgId, Integer stopId, UUID systemId) {
        if (afcDeviceRepository.existsByDeviceSerial(serial)) {
            return;
        }
        afcDeviceRepository.save(AfcDevice.builder()
                .deviceSerial(serial)
                .deviceType(type)
                .organizationId(orgId)
                .stopId(stopId)
                .status(DeviceStatus.ACTIVE)
                .createdBy(systemId)
                .updatedBy(systemId)
                .build());
    }

    private record StopCum(String stopCode, short seqNo, int cumM) {}
}
