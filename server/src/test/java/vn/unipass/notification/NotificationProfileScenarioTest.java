package vn.unipass.notification;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import vn.unipass.dto.response.entitlement.EntitlementApplicationResponse;
import vn.unipass.dto.response.identity.PassengerIdentityStatusResponse;
import vn.unipass.passenger.EntitlementScenarioSupport;
import vn.unipass.service.EntitlementReviewService;
import vn.unipass.service.IdentityReviewService;
import vn.unipass.service.PassengerEntitlementApplicationService;
import vn.unipass.service.PassengerIdentityApplicationService;

/**
 * UNI-81 TEST.md T2, T3, T24, T25, T26: identity and entitlement applications on a real PostgreSQL: who is told when a passenger submits,
 * and what the passenger reads when staff decide. The reviewers are the seeded staff of the permission: metro.operator-staff holds
 * IDENTITY:REVIEW (V32) and fmc.support-agent holds ENTITLEMENT:REVIEW (V17); fmc.clearing-operator holds neither.
 * Source: .vibe/UNI-81/SPECS.md B15, B19, Q5, Q7, Q22, Q23, Q29.
 */
@TestPropertySource(properties = {
        "unipass.tap.gps-stop-radius-meters=100",
        "unipass.tap.same-trip-minutes=30",
        "spring.data.redis.port=1",
        "spring.data.redis.connect-timeout=300ms",
        "spring.data.redis.timeout=300ms"
})
class NotificationProfileScenarioTest extends EntitlementScenarioSupport {

    private static final String CCCD = "012345678901";
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static Path photoDirectory;

    @DynamicPropertySource
    static void identityPhotoStorage(DynamicPropertyRegistry registry) throws Exception {
        if (photoDirectory == null) {
            photoDirectory = Files.createTempDirectory("unipass-notification-photo-");
        }
        registry.add("unipass.physical-card.upload-dir", () -> photoDirectory.toString());
        registry.add("unipass.physical-card.id-number-pepper", () -> "test-physical-card-id-pepper-32chars!!!!");
    }

    @Autowired
    PassengerIdentityApplicationService identityApplication;

    @Autowired
    IdentityReviewService identityReview;

    @Autowired
    PassengerEntitlementApplicationService entitlementApplication;

    @Autowired
    EntitlementReviewService entitlementReview;

    @BeforeEach
    void cleanNotificationsAndKeepStaffRolesInForce() {
        admin().update("delete from tblNotification");
        admin().update("update tblUserRole set ValidFrom = timestamptz '2020-01-01' where UserAccountId in "
                + "(select UserAccountId from tblUserAccount where UserType = 'STAFF')");
    }

    // ----------------------------------------------------------------------------------------------- helpers

    // The fake card reader "reads" the digits in the file name (FakeCccdOcrService).
    private static MockMultipartFile photo(String idNumber) {
        byte[] png = Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==");
        return new MockMultipartFile("photo", "cccd-" + idNumber + ".png", "image/png", png);
    }

    private UUID staff(String loginLocalPart) {
        return admin().queryForObject("select UserAccountId from tblUserAccount where LoginIdentifier like ?", UUID.class, loginLocalPart + "@%");
    }

    private List<Map<String, Object>> forPassenger(UUID passengerId, String templateCode, String channel) {
        return admin().queryForList("select n.* from tblNotification n join tblNotificationTemplate t on t.NotificationTemplateId = n.NotificationTemplateId "
                + "where n.PassengerId = ? and t.TemplateCode = ? and n.Channel = ? order by n.NotificationId", passengerId, templateCode, channel);
    }

    private List<Map<String, Object>> forStaff(UUID userAccountId, String templateCode, String channel) {
        return admin().queryForList("select n.* from tblNotification n join tblNotificationTemplate t on t.NotificationTemplateId = n.NotificationTemplateId "
                + "where n.UserAccountId = ? and t.TemplateCode = ? and n.Channel = ? order by n.NotificationId", userAccountId, templateCode, channel);
    }

    private PassengerIdentityStatusResponse submitIdentity(Pax pax) {
        return identityApplication.submit(pax.userId(), CCCD, photo(CCCD), photo(CCCD));
    }

    private EntitlementApplicationResponse submitStudent(Pax pax) {
        return entitlementApplication.submitApplication(pax.userId(), "PRIORITY_STUDENT", "Nguyen Van D", LocalDate.of(1999, 3, 3), "0934567890",
                "Đại học Công nghệ — ĐHQGHN", null, null, pngFile(), null);
    }

    // ----------------------------------------------------------------------------------------------- T24, T26

    @Test
    @DisplayName("T24 Q27: the ID is read and approved by the server, so no staff are asked to review an identity")
    void t24_noStaffIsAskedToReviewAnIdentity() {
        Pax pax = newPassenger("EMAIL_OTP");

        submitIdentity(pax);

        assertThat(forStaff(staff("metro.operator-staff"), "IDENTITY_SUBMITTED", "IN_APP")).isEmpty();
        assertThat(forStaff(staff("fmc.support-agent"), "IDENTITY_SUBMITTED", "IN_APP")).isEmpty();
        assertThat(forStaff(staff("fmc.clearing-operator"), "IDENTITY_SUBMITTED", "IN_APP")).isEmpty();
    }

    @Test
    @DisplayName("T25 a submitted entitlement application with two photos reaches the staff who hold ENTITLEMENT:REVIEW, with the type, the passenger and '2 tệp minh chứng' (Q22)")
    void t25_entitlementSubmittedReachesTheReviewers() {
        Pax pax = newPassenger("COUNTER_VERIFIED");

        entitlementApplication.submitApplication(pax.userId(), "FREE_POOR", "Nguyen Van C", LocalDate.of(1990, 1, 1), "0923456789",
                "UBND phường C", null, null, pngFile(), pngFile());

        String typeName = admin().queryForObject("select EntitlementName from tblEntitlementType where EntitlementCode = 'FREE_POOR'", String.class);
        List<Map<String, Object>> reviewerInApp = forStaff(staff("fmc.support-agent"), "ENTITLEMENT_SUBMITTED", "IN_APP");
        assertThat(reviewerInApp).hasSize(1);
        assertThat(reviewerInApp.get(0).get("title")).isEqualTo("Hồ sơ miễn giảm mới chờ duyệt: Nguyen Van C");
        assertThat((String) reviewerInApp.get(0).get("body")).contains("Hành khách Nguyen Van C").contains(typeName)
                .contains("kèm 2 tệp minh chứng").contains("màn Duyệt miễn giảm");
        assertThat(forStaff(staff("fmc.support-agent"), "ENTITLEMENT_SUBMITTED", "EMAIL")).hasSize(1);
        assertThat(forStaff(staff("metro.operator-staff"), "ENTITLEMENT_SUBMITTED", "IN_APP")).isEmpty();
    }

    @Test
    @DisplayName("T26 the passenger who filed a concession is told it was received, in the app only, with the type (Q23)")
    void t26_passengerIsToldTheApplicationWasReceived() {
        Pax verified = newPassenger("COUNTER_VERIFIED");
        submitStudent(verified);

        String typeName = admin().queryForObject("select EntitlementName from tblEntitlementType where EntitlementCode = 'PRIORITY_STUDENT'", String.class);
        List<Map<String, Object>> entitlementReceived = forPassenger(verified.passengerId(), "ENTITLEMENT_RECEIVED", "IN_APP");
        assertThat(entitlementReceived).hasSize(1);
        assertThat((String) entitlementReceived.get(0).get("body")).contains(typeName).contains("kèm 1 tệp minh chứng");
        assertThat(forPassenger(verified.passengerId(), "ENTITLEMENT_RECEIVED", "EMAIL")).isEmpty();
    }

    // ----------------------------------------------------------------------------------------------- T2, T3

    @Test
    @DisplayName("T2 Q27: a card read and approved at once tells the passenger 'đã được duyệt' with the masked CCCD and the next step")
    void t2_identityApprovalReachesThePassengerAtOnce() {
        Pax approved = newPassenger("EMAIL_OTP");

        submitIdentity(approved);

        List<Map<String, Object>> approvedInApp = forPassenger(approved.passengerId(), "IDENTITY_REVIEWED", "IN_APP");
        assertThat(approvedInApp).hasSize(1);
        assertThat(approvedInApp.get(0).get("title")).isEqualTo("Hồ sơ định danh đã được duyệt");
        assertThat((String) approvedInApp.get(0).get("body")).contains("(CCCD ****8901)").contains("đã được duyệt lúc")
                .contains("Bạn đã có thể mua vé và nộp hồ sơ miễn giảm.").doesNotContain("Lý do");
        assertThat(forPassenger(approved.passengerId(), "IDENTITY_REVIEWED", "EMAIL")).hasSize(1);
    }

    @Test
    @DisplayName("T3 staff approve an entitlement: valid from today to today plus 12 months; staff reject with a reason: the reason and how to resubmit (UNI-102 T5, Q29)")
    void t3_entitlementReviewResultReachesThePassenger() {
        Pax approvedPax = newPassenger("COUNTER_VERIFIED");
        EntitlementApplicationResponse created = submitStudent(approvedPax);

        admin().update("insert into tblEntitlementEvidence (PassengerEntitlementId, DocumentType, StorageKey, Sha256, UploadedAt) "
                + "values (?, 'FACE_PHOTO', ?, repeat('a', 64), now())", created.getPassengerEntitlementId(), "entitlements/test/face/t.jpg");
        entitlementReview.approve(created.getPassengerEntitlementId(), staff("fmc.support-agent"));

        String typeName = admin().queryForObject("select EntitlementName from tblEntitlementType where EntitlementCode = 'PRIORITY_STUDENT'", String.class);
        LocalDate today = LocalDate.now(clock);
        List<Map<String, Object>> approvedInApp = forPassenger(approvedPax.passengerId(), "ENTITLEMENT_REVIEWED", "IN_APP");
        assertThat(approvedInApp).hasSize(1);
        assertThat(approvedInApp.get(0).get("title")).isEqualTo("Hồ sơ miễn giảm " + typeName + " đã được duyệt");
        assertThat((String) approvedInApp.get(0).get("body"))
                .contains("Miễn giảm có hiệu lực từ " + today.format(DAY) + " đến " + today.plusMonths(12).format(DAY) + ".");
        assertThat(forPassenger(approvedPax.passengerId(), "ENTITLEMENT_REVIEWED", "EMAIL")).hasSize(1);

        Pax rejectedPax = newPassenger("COUNTER_VERIFIED");
        EntitlementApplicationResponse second = submitStudent(rejectedPax);

        entitlementReview.reject(second.getPassengerEntitlementId(), staff("fmc.support-agent"), "ảnh mờ");

        List<Map<String, Object>> rejectedInApp = forPassenger(rejectedPax.passengerId(), "ENTITLEMENT_REVIEWED", "IN_APP");
        assertThat(rejectedInApp).hasSize(1);
        assertThat((String) rejectedInApp.get(0).get("body")).contains("Lý do: ảnh mờ.").contains("Vui lòng kiểm tra lý do và nộp lại hồ sơ.");
        assertThat(forPassenger(rejectedPax.passengerId(), "ENTITLEMENT_REVIEWED", "EMAIL")).hasSize(1);
    }
}
