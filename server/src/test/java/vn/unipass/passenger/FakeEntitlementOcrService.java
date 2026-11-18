package vn.unipass.passenger;

import org.springframework.web.multipart.MultipartFile;
import vn.unipass.dto.response.entitlement.EntitlementOcrResponse;
import vn.unipass.service.EntitlementOcrService;

/** Stands in for the Gemini proof reader in the scenario suites: the proof always shows the same name as the fake card. */
public class FakeEntitlementOcrService implements EntitlementOcrService {

    @Override
    public EntitlementOcrResponse extract(String entitlementCode, MultipartFile primary, MultipartFile extra) {
        return EntitlementOcrResponse.builder().fullName("Nguyen Van A").build();
    }
}
