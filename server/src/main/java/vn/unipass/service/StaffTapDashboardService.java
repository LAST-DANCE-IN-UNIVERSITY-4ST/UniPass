package vn.unipass.service;

import java.time.LocalDate;
import vn.unipass.dto.response.dashboard.StaffTapDashboardResponse;

/** Builds the staff tap/ride dashboard payload. */
public interface StaffTapDashboardService {

    /**
     * @param fromInclusive start business date (nullable → default window ending today)
     * @param toInclusive end business date (nullable → today Asia/Ho_Chi_Minh)
     */
    /**
     * @param modeFilter optional {@code ALL} | {@code BUS} | {@code METRO}; blank/null → ALL (bus + metro).
     */
    StaffTapDashboardResponse load(LocalDate fromInclusive, LocalDate toInclusive, String modeFilter);
}
