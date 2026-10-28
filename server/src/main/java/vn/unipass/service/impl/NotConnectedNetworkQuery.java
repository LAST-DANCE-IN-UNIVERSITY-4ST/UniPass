package vn.unipass.service.impl;

import vn.unipass.service.NetworkQuery;

/**
 * Default of production until module Đo supplies the real NetworkQuery: it refuses, so no fare is held on a guessed distance.
 * Not a Spring bean on purpose; RideWalletServiceImpl uses it only when no NetworkQuery bean exists (UNI-27 D1).
 */
public class NotConnectedNetworkQuery implements NetworkQuery {

    private static final String MESSAGE = "NetworkQuery of module Đo is not connected yet";

    @Override
    public int distanceMetres(int routeVariantId, int fromSeqNo, int toSeqNo) {
        throw new IllegalStateException(MESSAGE);
    }

    @Override
    public int distanceToTerminalMetres(int routeVariantId, int fromSeqNo) {
        throw new IllegalStateException(MESSAGE);
    }
}
