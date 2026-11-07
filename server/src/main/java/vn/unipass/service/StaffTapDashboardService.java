package vn.unipass.service;

import vn.unipass.dto.response.dashboard.StaffTapDashboardResponse;

/** Builds the staff tap/ride dashboard payload. */
public interface StaffTapDashboardService {

    /**
     * @param days trailing calendar days including today (clamped 7..30)
     */
    StaffTapDashboardResponse load(int days);
}
