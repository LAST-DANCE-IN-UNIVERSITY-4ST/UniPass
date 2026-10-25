package vn.unipass.auth;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Test-only endpoint guarded by SETTLEMENT:APPROVE, to check permission checks (srs-01 UP-IAM-04, TEST T41, T42). */
@RestController
public class PermissionProbeController {

    public static final String PATH = "/api/v1/test-probe/settlement-approve";

    @GetMapping(PATH)
    @PreAuthorize("hasAuthority('SETTLEMENT:APPROVE')")
    public String settlementApprove() {
        return "ok";
    }
}
