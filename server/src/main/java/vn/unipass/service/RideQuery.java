package vn.unipass.service;

import java.time.LocalDate;
import java.util.List;
import vn.unipass.domain.clearing.SingleRideFare;

/**
 * Interface of module Đo (Bảo), used by the settlement run to read single-ride revenue. Which rides count (paid by wallet,
 * no cash, no free entitlement, no time pass) is the provider's rule. Until Bảo ships the real one, NotConnectedRideQuery
 * answers with no rides. Source: docs/specs/architecture/03-giao-dien-module.md (RideQuery); srs-08 UP-CLR-02, UP-CLR-18,
 * Q11, Q82, Q83, Q90; UNI-66 Q3.
 */
public interface RideQuery {

    /** Single-ride fares summed per organization, route and business date from {@code from} to {@code to} (both included). */
    List<SingleRideFare> singleRideFares(LocalDate from, LocalDate to);
}
