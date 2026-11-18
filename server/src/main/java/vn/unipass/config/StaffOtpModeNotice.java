package vn.unipass.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Warns at startup when staff login runs without OTP, so nobody takes demo mode for the standard mode
 * (UNI-76 Q3; srs-01 UP-IAM-21, QĐ 3680 Điều 12.8.d).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StaffOtpModeNotice implements ApplicationRunner {

    private final AuthProperties authProperties;

    // Logs one WARN line when AUTH_STAFF_LOGIN_OTP_ENABLED is false.
    @Override
    public void run(ApplicationArguments args) {
        if (!authProperties.staffLoginOtpEnabled()) {
            log.warn("[StaffOtpModeNotice] AUTH_STAFF_LOGIN_OTP_ENABLED=false: staff log in with password only. "
                    + "Demo mode, not the standard of UP-IAM-21 and QĐ 3680 Điều 12.8.d.");
        }
    }
}
