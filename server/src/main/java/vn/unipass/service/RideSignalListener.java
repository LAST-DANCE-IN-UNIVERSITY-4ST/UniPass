package vn.unipass.service;

import java.util.UUID;

/** Tells the open web streams of an account that its ride changed (tap-in or tap-out), so the QR screen refreshes at once. Display signal only: no amount travels on it. */
public interface RideSignalListener {

    /** Called after the tap transaction committed. */
    void onRideChanged(UUID userAccountId);
}
