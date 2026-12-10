package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.dto.request.ticket.CreateTicketOrderRequest;
import vn.unipass.dto.request.ticket.TicketOrderLineRequest;
import vn.unipass.dto.response.ticket.TicketOrderResponse;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * UNI-97 TEST.md T-PP1..T-PP5: an order for a day, week or month pass needs a verified citizen ID and a face on file, and a face counts
 * only from an APPROVED identity or an APPROVED entitlement application, never a PENDING one. Source: .vibe/UNI-97/SPECS.md §4.15 Q99, Q101.
 * A single ride is not an order, so the rule never touches it (T-PP4, by design).
 */
class TicketOrderIdentityScenarioTest extends TicketSalesScenarioSupport {

    private TicketOrderResponse placeMonthPass(Wallet w) throws Exception {
        CreateTicketOrderRequest request = CreateTicketOrderRequest.builder().transitAccountId(w.transitAccountId())
                .lines(List.of(TicketOrderLineRequest.builder().productCode("MULTI_MONTH").quantity(1).build())).build();
        return asRider(w, () -> orders.createOrder(request, clientKey())).body();
    }

    private void assertRefusedAsIdentityRequired(Wallet w) {
        assertThatThrownBy(() -> placeMonthPass(w))
                .isInstanceOfSatisfying(AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PERIOD_PASS_IDENTITY_REQUIRED));
        assertThat(orderCount(w.transitAccountId())).isZero();
    }

    // An application of this rider with the given status, holding one FACE_PHOTO file. Any existing entitlement type serves, the rule reads only the status.
    private void applicationWithFace(Wallet w, String approvalStatus) {
        applicationWithFace(w, approvalStatus, null);
    }

    // validTo = null means no end date; a date in the past makes an APPROVED application no longer valid.
    private void applicationWithFace(Wallet w, String approvalStatus, String validToSql) {
        UUID id = UUID.randomUUID();
        Integer legal = admin().query("select LegalDocumentId from tblLegalDocument limit 1", rs -> rs.next() ? rs.getInt(1) : null);
        if (legal == null) {
            legal = admin().queryForObject("insert into tblLegalDocument (DocumentCode, Title, IssuingBody, DocumentStatus, CreatedBy, UpdatedBy) "
                    + "values ('QD_IDENTITY_TEST', 'QD test', 'UBND', 'OFFICIAL', ?, ?) returning LegalDocumentId", Integer.class, SYSTEM_ID, SYSTEM_ID);
        }
        admin().update("insert into tblEntitlementType (EntitlementCode, EntitlementName, EntitlementClass, AutoDerivedFromDob, RequiresEvidence, "
                + "LegalDocumentId, CreatedBy, UpdatedBy) select 'PRIORITY_STUDENT', 'Học sinh, sinh viên', 'PRIORITY', false, true, ?, ?, ? "
                + "where not exists (select 1 from tblEntitlementType where EntitlementCode = 'PRIORITY_STUDENT')", legal, SYSTEM_ID, SYSTEM_ID);
        short typeId = admin().queryForObject("select EntitlementTypeId from tblEntitlementType where EntitlementCode = 'PRIORITY_STUDENT'", Short.class);
        admin().update("insert into tblPassengerEntitlement (PassengerEntitlementId, PassengerId, EntitlementTypeId, ApprovalStatus, ValidFrom, ValidTo, "
                + "SourceChannel, CreatedBy, UpdatedBy) values (?, ?, ?, ?, current_date - 60, " + (validToSql == null ? "null" : validToSql)
                + ", 'APP', ?, ?)",
                id, w.passengerId(), typeId, approvalStatus, w.userId(), w.userId());
        admin().update("insert into tblEntitlementEvidence (PassengerEntitlementId, DocumentType, StorageKey, Sha256, UploadedAt) "
                + "values (?, 'FACE_PHOTO', 'face.png', repeat('b', 64), now())", id);
    }

    private void identityWithoutPhoto(Wallet w) {
        admin().update("update tblPassengerIdentity set PhotoStorageKey = null, PhotoSha256 = null where PassengerId = ?", w.passengerId());
    }

    @Test
    @DisplayName("UNI-97 T-PP1 a rider with no citizen ID on file is refused 422 PERIOD_PASS_IDENTITY_REQUIRED and no order is stored")
    void noIdentityIsRefused() {
        Wallet w = rider(false, 0);
        admin().update("delete from tblPassengerIdentity where PassengerId = ?", w.passengerId());

        assertRefusedAsIdentityRequired(w);
    }

    @Test
    @DisplayName("UNI-97 T-PP1b a citizen ID still PENDING review does not count as verified")
    void pendingIdentityIsRefused() {
        Wallet w = rider(false, 0);
        admin().update("update tblPassengerIdentity set ReviewStatus = 'PENDING' where PassengerId = ?", w.passengerId());

        assertRefusedAsIdentityRequired(w);
    }

    @Test
    @DisplayName("UNI-97 T-PP2 an APPROVED citizen ID with no photo and a face only on a PENDING application is refused")
    void faceOnPendingApplicationIsRefused() {
        Wallet w = rider(false, 0);
        identityWithoutPhoto(w);
        applicationWithFace(w, "PENDING");

        assertRefusedAsIdentityRequired(w);
    }

    @Test
    @DisplayName("UNI-97 T-PP3 an APPROVED citizen ID with its own photo lets the rider place the order")
    void approvedIdentityWithPhotoIsAccepted() throws Exception {
        Wallet w = rider(false, 0);

        TicketOrderResponse placed = placeMonthPass(w);

        assertThat(placed.getTicketOrderId()).isNotNull();
        assertThat(orderCount(w.transitAccountId())).isEqualTo(1);
    }

    @Test
    @DisplayName("UNI-97 T-PP5 an APPROVED citizen ID with no photo and a face on an APPROVED application lets the rider place the order")
    void faceOnApprovedApplicationIsAccepted() throws Exception {
        Wallet w = rider(false, 0);
        identityWithoutPhoto(w);
        applicationWithFace(w, "APPROVED");

        TicketOrderResponse placed = placeMonthPass(w);

        assertThat(placed.getTicketOrderId()).isNotNull();
    }

    @Test
    @DisplayName("UNI-97 T-PP6 a face on an APPROVED application whose end date has passed does not count (Q108)")
    void faceOnExpiredApplicationIsRefused() {
        Wallet w = rider(false, 0);
        identityWithoutPhoto(w);
        applicationWithFace(w, "APPROVED", "current_date - 1");

        assertRefusedAsIdentityRequired(w);
    }

    @Test
    @DisplayName("UNI-97 T-PP7 a face on an APPROVED application that ends today still counts (Q108)")
    void faceOnApplicationEndingTodayIsAccepted() throws Exception {
        Wallet w = rider(false, 0);
        identityWithoutPhoto(w);
        applicationWithFace(w, "APPROVED", "current_date");

        assertThat(placeMonthPass(w).getTicketOrderId()).isNotNull();
    }
}
