package vn.unipass.service.impl;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UNI-27 TEST.md U8: until module Đo connects NetworkQuery, the default refuses instead of answering a guessed distance (D1). */
class NotConnectedNetworkQueryTest {

    private final NotConnectedNetworkQuery query = new NotConnectedNetworkQuery();

    @Test
    @DisplayName("UNI-27 U8a the default refuses a distance between two stops (D1)")
    void u8a_distanceBetweenRefused() {
        assertThrows(IllegalStateException.class, () -> query.distanceMetres(1, 1, 2));
    }

    @Test
    @DisplayName("UNI-27 U8b the default refuses a distance to the terminal (D1)")
    void u8b_distanceToTerminalRefused() {
        assertThrows(IllegalStateException.class, () -> query.distanceToTerminalMetres(1, 1));
    }

    @Test
    @DisplayName("UNI-59 the default refuses zoneCode until Đo connects")
    void zoneCodeRefused() {
        assertThrows(IllegalStateException.class, () -> query.zoneCode(1));
    }

    @Test
    @DisplayName("UNI-59 the default refuses operatorOrganizationId until Đo connects")
    void operatorRefused() {
        assertThrows(IllegalStateException.class, () -> query.operatorOrganizationId(1, java.time.LocalDate.parse("2026-11-02")));
    }
}

