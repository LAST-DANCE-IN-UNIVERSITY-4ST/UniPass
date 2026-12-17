package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.ByteBuffer;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import vn.unipass.dto.response.wallet.FareMediumLookup;
import vn.unipass.dto.response.wallet.FareMediumResponse;
import vn.unipass.dto.response.wallet.QrCodeResponse;
import vn.unipass.enums.FareMediumStatus;
import vn.unipass.enums.MediumType;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.security.QrCodeSigner;
import vn.unipass.service.FareMediumService;
import vn.unipass.service.calculator.QrCodeFormat;

/**
 * UNI-28 TEST.md T1 to T15, T17, T19: the card service called as module Đo calls it (no login, no HTTP), on a real PostgreSQL.
 * The only number is 30 seconds, the life of a QR (05 §4.3, ticket, Q8).
 */
class FareMediumScenarioTest extends WalletScenarioSupport {

    @Autowired
    private FareMediumService media;

    @Test
    @DisplayName("UNI-28 T1 activating a virtual card writes one ACTIVE APP_QR row with a hashed token, the key label and no expiry (1.1, 1.6, Q4, D9, D10)")
    void t1_activateAppQr() {
        Wallet a = newWallet("ACTIVE");
        Instant issuedAt = clock.instant();

        FareMediumResponse card = media.activateCard(a.transitAccountId(), MediumType.APP_QR, null);

        List<Map<String, Object>> rows = mediaRows(a.transitAccountId());
        assertThat(rows).hasSize(1);
        Map<String, Object> row = rows.get(0);
        assertThat(row).containsEntry("faremediumid", card.getFareMediumId())
                .containsEntry("mediumtype", "APP_QR")
                .containsEntry("status", "ACTIVE")
                .containsEntry("keyref", TestQrKeys.KEY_REF)
                .containsEntry("tokenlast4", last4(card.getFareMediumId().toString()));
        assertThat(((Timestamp) row.get("issuedat")).toInstant()).isEqualTo(issuedAt);
        assertThat(row.get("expiresat")).isNull();
        assertThat(row.get("blockedat")).isNull();
        byte[] tokenHash = (byte[]) row.get("tokenhash");
        assertThat(tokenHash).hasSize(32).isNotEqualTo(uuidBytes(card.getFareMediumId()));
    }

    @Test
    @DisplayName("UNI-28 T2 a second APP_QR or NFC_CARD while the first is ACTIVE is refused with ACTIVE_CARD_ALREADY_EXISTS and changes nothing (1.1, UP-WAL-02)")
    void t2_secondCardRefused() {
        Wallet a = newWallet("ACTIVE");
        FareMediumResponse first = media.activateCard(a.transitAccountId(), MediumType.APP_QR, null);

        assertError(() -> media.activateCard(a.transitAccountId(), MediumType.APP_QR, null), ErrorCode.ACTIVE_CARD_ALREADY_EXISTS);
        assertError(() -> media.activateCard(a.transitAccountId(), MediumType.NFC_CARD, uid()), ErrorCode.ACTIVE_CARD_ALREADY_EXISTS);

        List<Map<String, Object>> rows = mediaRows(a.transitAccountId());
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0)).containsEntry("faremediumid", first.getFareMediumId()).containsEntry("status", "ACTIVE");
    }

    @Test
    @DisplayName("UNI-28 T3 a CCCD_CHIP does not count toward the single ACTIVE card, in either order (1.3, UP-WAL-04)")
    void t3_cccdDoesNotCount() {
        Wallet a = newWallet("ACTIVE");
        Wallet b = newWallet("ACTIVE");

        media.activateCard(a.transitAccountId(), MediumType.CCCD_CHIP, uid());
        media.activateCard(a.transitAccountId(), MediumType.APP_QR, null);
        media.activateCard(b.transitAccountId(), MediumType.NFC_CARD, uid());
        media.activateCard(b.transitAccountId(), MediumType.CCCD_CHIP, uid());

        assertThat(mediaRows(a.transitAccountId())).extracting(row -> row.get("mediumtype")).containsExactlyInAnyOrder("CCCD_CHIP", "APP_QR");
        assertThat(mediaRows(b.transitAccountId())).extracting(row -> row.get("mediumtype")).containsExactlyInAnyOrder("NFC_CARD", "CCCD_CHIP");
        assertThat(mediaRows(a.transitAccountId())).extracting(row -> row.get("status")).containsOnly("ACTIVE");
        assertThat(mediaRows(b.transitAccountId())).extracting(row -> row.get("status")).containsOnly("ACTIVE");
    }

    @Test
    @DisplayName("UNI-28 T4 changing the card type blocks the old card with the reason and activates the new one: one ACTIVE card remains (1.2, UP-WAL-03)")
    void t4_switchCard() {
        Wallet a = newWallet("ACTIVE");
        FareMediumResponse old = media.activateCard(a.transitAccountId(), MediumType.APP_QR, null);
        String uid = uid();

        FareMediumResponse fresh = media.switchCard(a.transitAccountId(), MediumType.NFC_CARD, uid, "đổi sang thẻ cứng");

        Map<String, Object> oldRow = rowOf(old.getFareMediumId());
        assertThat(oldRow).containsEntry("status", "BLOCKED").containsEntry("blockreason", "đổi sang thẻ cứng");
        assertThat(oldRow.get("blockedat")).isNotNull();
        assertThat(rowOf(fresh.getFareMediumId())).containsEntry("status", "ACTIVE").containsEntry("mediumtype", "NFC_CARD");
        assertThat(activeCardCount(a.transitAccountId())).isEqualTo(1);
    }

    @Test
    @DisplayName("UNI-28 T5 if the new card cannot be activated the old one stays ACTIVE: block and activate are one transaction (1.2, Q5 b)")
    void t5_switchIsAllOrNothing() {
        Wallet owner = newWallet("ACTIVE");
        Wallet a = newWallet("ACTIVE");
        String taken = uid();
        media.activateCard(owner.transitAccountId(), MediumType.NFC_CARD, taken);
        FareMediumResponse old = media.activateCard(a.transitAccountId(), MediumType.APP_QR, null);

        assertError(() -> media.switchCard(a.transitAccountId(), MediumType.NFC_CARD, taken, "đổi thẻ"), ErrorCode.FARE_MEDIUM_ALREADY_BOUND);

        assertThat(rowOf(old.getFareMediumId())).containsEntry("status", "ACTIVE");
        assertThat(rowOf(old.getFareMediumId()).get("blockedat")).isNull();
        assertThat(mediaRows(a.transitAccountId())).hasSize(1);
    }

    @Test
    @DisplayName("UNI-28 T6 switching an account that has no card just activates the new one (1.2, Q5 b)")
    void t6_switchWithoutOldCard() {
        Wallet a = newWallet("ACTIVE");

        FareMediumResponse card = media.switchCard(a.transitAccountId(), MediumType.APP_QR, null, "lần đầu");

        assertThat(mediaRows(a.transitAccountId())).hasSize(1);
        assertThat(rowOf(card.getFareMediumId())).containsEntry("status", "ACTIVE");
    }

    @Test
    @DisplayName("UNI-28 T7 blocking: BLOCKED and LOST need a reason and an ACTIVE card; a blocked card is never activated again (Q5 a, c)")
    void t7_blockMedium() {
        Wallet a = newWallet("ACTIVE");
        String uid = uid();
        FareMediumResponse nfc = media.activateCard(a.transitAccountId(), MediumType.NFC_CARD, uid);
        Wallet b = newWallet("ACTIVE");
        FareMediumResponse qr = media.activateCard(b.transitAccountId(), MediumType.APP_QR, null);

        assertError(() -> media.blockMedium(nfc.getFareMediumId(), FareMediumStatus.BLOCKED, "  "), ErrorCode.BLOCK_REASON_REQUIRED);
        assertThat(rowOf(nfc.getFareMediumId())).containsEntry("status", "ACTIVE");
        media.blockMedium(nfc.getFareMediumId(), FareMediumStatus.BLOCKED, "mất thẻ");
        media.blockMedium(qr.getFareMediumId(), FareMediumStatus.LOST, "báo mất");

        Map<String, Object> blocked = rowOf(nfc.getFareMediumId());
        assertThat(blocked).containsEntry("status", "BLOCKED").containsEntry("blockreason", "mất thẻ");
        assertThat(blocked.get("blockedat")).isNotNull();
        assertThat(rowOf(qr.getFareMediumId())).containsEntry("status", "LOST");
        assertError(() -> media.blockMedium(nfc.getFareMediumId(), FareMediumStatus.BLOCKED, "lần hai"), ErrorCode.FARE_MEDIUM_NOT_ACTIVE);
        assertError(() -> media.blockMedium(UUID.randomUUID(), FareMediumStatus.BLOCKED, "không có"), ErrorCode.FARE_MEDIUM_NOT_FOUND);
        assertError(() -> media.activateCard(a.transitAccountId(), MediumType.NFC_CARD, uid), ErrorCode.FARE_MEDIUM_ALREADY_BOUND);
        assertThat(rowOf(nfc.getFareMediumId())).containsEntry("status", "BLOCKED");
    }

    @Test
    @DisplayName("UNI-28 T8 an account that does not exist is WALLET_NOT_FOUND, a SUSPENDED or CLOSED one is WALLET_NOT_ACTIVE, and nothing is written (Q4)")
    void t8_accountStates() {
        Wallet suspended = newWallet("SUSPENDED");
        Wallet closed = newWallet("CLOSED");

        assertError(() -> media.activateCard(UUID.randomUUID(), MediumType.APP_QR, null), ErrorCode.WALLET_NOT_FOUND);
        assertError(() -> media.activateCard(suspended.transitAccountId(), MediumType.APP_QR, null), ErrorCode.WALLET_NOT_ACTIVE);
        assertError(() -> media.activateCard(closed.transitAccountId(), MediumType.APP_QR, null), ErrorCode.WALLET_NOT_ACTIVE);

        assertThat(mediaRows(suspended.transitAccountId())).isEmpty();
        assertThat(mediaRows(closed.transitAccountId())).isEmpty();
    }

    @Test
    @DisplayName("UNI-28 T9 the UID is stored only as a hash plus its last four characters; the same UID cannot be bound twice (1.6, D9)")
    void t9_uidIsHashed() {
        Wallet a = newWallet("ACTIVE");
        Wallet b = newWallet("ACTIVE");
        String uid = uid();

        FareMediumResponse card = media.activateCard(a.transitAccountId(), MediumType.NFC_CARD, uid);

        Map<String, Object> row = rowOf(card.getFareMediumId());
        assertThat(row).containsEntry("tokenlast4", last4(uid));
        assertThat((byte[]) row.get("tokenhash")).hasSize(32).isNotEqualTo(uid.getBytes());
        assertThat(row.values().toString()).doesNotContain(uid);
        assertError(() -> media.activateCard(b.transitAccountId(), MediumType.NFC_CARD, uid), ErrorCode.FARE_MEDIUM_ALREADY_BOUND);
        assertThat(mediaRows(b.transitAccountId())).isEmpty();
    }

    @Test
    @DisplayName("UNI-28 T10 a QR is UP1.<card id>.<issued-at seconds>.<Ed25519 signature>, valid for 30 seconds, and verifies with the public key (1.4, Q6, Q7, Q8)")
    void t10_issueQr() throws Exception {
        Wallet a = newWallet("ACTIVE");
        FareMediumResponse card = media.activateCard(a.transitAccountId(), MediumType.APP_QR, null);
        Instant t = clock.instant();

        QrCodeResponse qr = media.issueQr(card.getFareMediumId());

        String[] pieces = qr.getQrCode().split("\\.");
        assertThat(pieces).hasSize(4);
        assertThat(pieces[0]).isEqualTo("UP1");
        assertThat(pieces[1]).isEqualTo(card.getFareMediumId().toString());
        assertThat(pieces[2]).isEqualTo(Long.toString(t.getEpochSecond()));
        assertThat(qr.getIssuedAt().toInstant()).isEqualTo(t);
        assertThat(qr.getExpiresAt().toInstant()).isEqualTo(t.plusSeconds(30));
        byte[] payload = ("UP1|" + pieces[1] + "|" + pieces[2]).getBytes();
        assertThat(verifies(media.qrPublicKey(), payload, Base64.getUrlDecoder().decode(pieces[3]))).isTrue();
        assertThat(media.qrPublicKey()).isEqualTo(TestQrKeys.PUBLIC_KEY);
    }

    @Test
    @DisplayName("UNI-28 T11 a fresh QR gives back the card, its account and its type (1.5, Q7)")
    void t11_findByQr() {
        Wallet a = newWallet("ACTIVE");
        FareMediumResponse card = media.activateCard(a.transitAccountId(), MediumType.APP_QR, null);

        FareMediumLookup lookup = media.findByQr(media.issueQr(card.getFareMediumId()).getQrCode());

        assertThat(lookup.fareMediumId()).isEqualTo(card.getFareMediumId());
        assertThat(lookup.transitAccountId()).isEqualTo(a.transitAccountId());
        assertThat(lookup.mediumType()).isEqualTo(MediumType.APP_QR);
    }

    @Test
    @DisplayName("UNI-28 T12 a QR works until it is 30 seconds old: 29 s yes, 30 s and 31 s no, and one issued in the future no (ticket, Q8)")
    void t12_qrAgeBoundary() {
        Wallet a = newWallet("ACTIVE");
        FareMediumResponse card = media.activateCard(a.transitAccountId(), MediumType.APP_QR, null);
        Instant t = clock.instant();
        String qr = media.issueQr(card.getFareMediumId()).getQrCode();

        clock.set(t.plusSeconds(29));
        assertThat(media.findByQr(qr).fareMediumId()).isEqualTo(card.getFareMediumId());
        clock.set(t.plusSeconds(30));
        assertError(() -> media.findByQr(qr), ErrorCode.QR_CODE_EXPIRED);
        clock.set(t.plusSeconds(31));
        assertError(() -> media.findByQr(qr), ErrorCode.QR_CODE_EXPIRED);
        clock.set(t.minusSeconds(1));
        assertError(() -> media.findByQr(qr), ErrorCode.QR_CODE_EXPIRED);
    }

    @Test
    @DisplayName("UNI-28 T13 a malformed, altered or wrongly signed QR is QR_CODE_INVALID, even when it is also old (1.5, D6)")
    void t13_invalidQr() {
        Wallet a = newWallet("ACTIVE");
        FareMediumResponse card = media.activateCard(a.transitAccountId(), MediumType.APP_QR, null);
        Instant t = clock.instant();
        String qr = media.issueQr(card.getFareMediumId()).getQrCode();
        String[] p = qr.split("\\.");
        long issuedAt = Long.parseLong(p[2]);
        QrCodeSigner other = new QrCodeSigner(TestQrKeys.OTHER_SIGNING_KEY, TestQrKeys.OTHER_PUBLIC_KEY, "other");
        String forged = QrCodeFormat.build(card.getFareMediumId(), issuedAt, other.sign(QrCodeFormat.payload(card.getFareMediumId(), issuedAt)));
        byte[] flipped = Base64.getUrlDecoder().decode(p[3]);
        flipped[0] ^= 1;

        assertError(() -> media.findByQr("abc"), ErrorCode.QR_CODE_INVALID);
        assertError(() -> media.findByQr("UP1." + UUID.randomUUID() + "." + p[2] + "." + p[3]), ErrorCode.QR_CODE_INVALID);
        assertError(() -> media.findByQr("UP1." + p[1] + "." + (issuedAt + 1) + "." + p[3]), ErrorCode.QR_CODE_INVALID);
        assertError(() -> media.findByQr("UP1." + p[1] + "." + p[2] + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(flipped)), ErrorCode.QR_CODE_INVALID);
        assertError(() -> media.findByQr(forged), ErrorCode.QR_CODE_INVALID);
        assertError(() -> media.findByQr("UP2." + p[1] + "." + p[2] + "." + p[3]), ErrorCode.QR_CODE_INVALID);
        clock.set(t.plusSeconds(100));
        assertError(() -> media.findByQr("UP1." + p[1] + "." + p[2] + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(flipped)), ErrorCode.QR_CODE_INVALID);
        assertError(() -> media.findByQr(qr), ErrorCode.QR_CODE_EXPIRED);
    }

    @Test
    @DisplayName("UNI-28 T14 a good fresh QR of a blocked, lost or expired card is FARE_MEDIUM_NOT_ACTIVE; an unknown card is not found; an NFC card has no QR (1.5, Q9)")
    void t14_qrOfUnusableCard() {
        QrCodeSigner signer = new QrCodeSigner(TestQrKeys.SIGNING_KEY, TestQrKeys.PUBLIC_KEY, TestQrKeys.KEY_REF);
        FareMediumResponse blocked = newQrCard();
        FareMediumResponse lost = newQrCard();
        FareMediumResponse expired = newQrCard();
        String blockedQr = media.issueQr(blocked.getFareMediumId()).getQrCode();
        String lostQr = media.issueQr(lost.getFareMediumId()).getQrCode();
        String expiredQr = media.issueQr(expired.getFareMediumId()).getQrCode();
        media.blockMedium(blocked.getFareMediumId(), FareMediumStatus.BLOCKED, "khóa");
        media.blockMedium(lost.getFareMediumId(), FareMediumStatus.LOST, "mất");
        admin().update("update tblFareMedium set ExpiresAt = ? where FareMediumId = ?",
                Timestamp.from(clock.instant().minusSeconds(3600)), expired.getFareMediumId());
        long now = clock.instant().getEpochSecond();
        UUID unknown = UUID.randomUUID();
        FareMediumResponse nfc = media.activateCard(newWallet("ACTIVE").transitAccountId(), MediumType.NFC_CARD, uid());

        assertError(() -> media.findByQr(blockedQr), ErrorCode.FARE_MEDIUM_NOT_ACTIVE);
        assertError(() -> media.findByQr(lostQr), ErrorCode.FARE_MEDIUM_NOT_ACTIVE);
        assertError(() -> media.findByQr(expiredQr), ErrorCode.FARE_MEDIUM_NOT_ACTIVE);
        assertError(() -> media.findByQr(QrCodeFormat.build(unknown, now, signer.sign(QrCodeFormat.payload(unknown, now)))), ErrorCode.FARE_MEDIUM_NOT_FOUND);
        assertError(() -> media.findByQr(QrCodeFormat.build(nfc.getFareMediumId(), now, signer.sign(QrCodeFormat.payload(nfc.getFareMediumId(), now)))),
                ErrorCode.QR_CODE_INVALID);
        assertError(() -> media.issueQr(blocked.getFareMediumId()), ErrorCode.FARE_MEDIUM_NOT_ACTIVE);
        assertThatThrownBy(() -> media.issueQr(nfc.getFareMediumId())).isInstanceOf(AppException.class)
                .hasMessage("Thẻ này không có mã QR");
    }

    @Test
    @DisplayName("UNI-28 T15 each issue gives a new QR; an older QR is not revoked and works until its own 30 seconds end (Q8)")
    void t15_refresh() {
        FareMediumResponse card = newQrCard();
        Instant t = clock.instant();
        String first = media.issueQr(card.getFareMediumId()).getQrCode();
        clock.set(t.plusSeconds(30));
        String second = media.issueQr(card.getFareMediumId()).getQrCode();

        clock.set(t.plusSeconds(29));
        assertThat(media.findByQr(first).fareMediumId()).isEqualTo(card.getFareMediumId());
        clock.set(t.plusSeconds(31));
        assertError(() -> media.findByQr(first), ErrorCode.QR_CODE_EXPIRED);
        assertThat(media.findByQr(second).fareMediumId()).isEqualTo(card.getFareMediumId());
        assertThat(second).isNotEqualTo(first);
    }

    @Test
    @DisplayName("UNI-28 T17 four simultaneous activations of a virtual card: one wins, three get ACTIVE_CARD_ALREADY_EXISTS (1.1)")
    void t17_simultaneousActivations() throws Exception {
        Wallet a = newWallet("ACTIVE");

        List<String> outcomes = inParallel(4, () -> activationOutcome(a));

        assertThat(outcomes).containsExactlyInAnyOrder("OK", "ACTIVE_CARD_ALREADY_EXISTS", "ACTIVE_CARD_ALREADY_EXISTS", "ACTIVE_CARD_ALREADY_EXISTS");
        assertThat(activeCardCount(a.transitAccountId())).isEqualTo(1);
        assertThat(mediaRows(a.transitAccountId())).hasSize(1);
    }

    @Test
    @DisplayName("UNI-28 T19 the audit log records activations, blocks and refused QRs, and never holds a QR, a UID or a signature (1.8, 1.6)")
    void t19_logsHoldNoSecrets() {
        Wallet a = newWallet("ACTIVE");
        String uid = uid();
        FareMediumResponse nfc = media.activateCard(a.transitAccountId(), MediumType.NFC_CARD, uid);
        FareMediumResponse qrCard = newQrCard();
        Instant t = clock.instant();
        String qr = media.issueQr(qrCard.getFareMediumId()).getQrCode();
        clock.set(t.plusSeconds(60));
        assertError(() -> media.findByQr(qr), ErrorCode.QR_CODE_EXPIRED);
        media.blockMedium(nfc.getFareMediumId(), FareMediumStatus.BLOCKED, "kiểm tra nhật ký");

        assertThat(systemLogCount("INFO", "NFC_CARD card " + nfc.getFareMediumId() + " activated")).isEqualTo(1);
        assertThat(systemLogCount("INFO", "Card " + nfc.getFareMediumId() + " set to BLOCKED")).isEqualTo(1);
        assertThat(systemLogCount("WARN", "QR refused: QR_CODE_EXPIRED")).isGreaterThanOrEqualTo(1);
        assertThat(systemLogCount("WARN", "UP1.") + systemLogCount("INFO", "UP1.")).isZero();
        assertThat(systemLogCount("WARN", uid) + systemLogCount("INFO", uid)).isZero();
        assertThat(systemLogCount("WARN", qr.split("\\.")[3]) + systemLogCount("INFO", qr.split("\\.")[3])).isZero();
    }

    // ----- helpers -----

    private static void assertError(ThrowingCallable call, ErrorCode code) {
        assertThatThrownBy(call).isInstanceOf(AppException.class).extracting("errorCode").isEqualTo(code);
    }

    // A fresh virtual card on a new wallet.
    private FareMediumResponse newQrCard() {
        return media.activateCard(newWallet("ACTIVE").transitAccountId(), MediumType.APP_QR, null);
    }

    // One activation attempt reduced to a word, so threads can be compared.
    private String activationOutcome(Wallet wallet) {
        try {
            media.activateCard(wallet.transitAccountId(), MediumType.APP_QR, null);
            return "OK";
        } catch (AppException exception) {
            return exception.getErrorCode().name();
        }
    }

    // A card UID that no other test uses, because the table keeps every row.
    private static String uid() {
        return "04" + Long.toHexString(ThreadLocalRandom.current().nextLong(1L << 40, 1L << 44)).toUpperCase();
    }

    private static String last4(String text) {
        return text.substring(text.length() - 4);
    }

    private static byte[] uuidBytes(UUID id) {
        return ByteBuffer.allocate(16).putLong(id.getMostSignificantBits()).putLong(id.getLeastSignificantBits()).array();
    }

    private List<Map<String, Object>> mediaRows(UUID transitAccountId) {
        return admin().queryForList("select * from tblFareMedium where TransitAccountId = ? order by IssuedAt, FareMediumId", transitAccountId);
    }

    private Map<String, Object> rowOf(UUID fareMediumId) {
        return admin().queryForMap("select * from tblFareMedium where FareMediumId = ?", fareMediumId);
    }

    private int activeCardCount(UUID transitAccountId) {
        Integer count = admin().queryForObject("select count(*) from tblFareMedium where TransitAccountId = ? and Status = 'ACTIVE' "
                + "and MediumType in ('APP_QR', 'NFC_CARD')", Integer.class, transitAccountId);
        return count == null ? 0 : count;
    }

    private static boolean verifies(String publicKeyBase64, byte[] payload, byte[] signature) throws Exception {
        PublicKey key = KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(publicKeyBase64)));
        Signature verifier = Signature.getInstance("Ed25519");
        verifier.initVerify(key);
        verifier.update(payload);
        return verifier.verify(signature);
    }
}
