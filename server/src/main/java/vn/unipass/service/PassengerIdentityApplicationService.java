package vn.unipass.service;

import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.dto.response.identity.PassengerIdentityStatusResponse;

/** Passenger submits ID photo for counter verification. Source: UNI-103 Q1, Q5, Q7. */
public interface PassengerIdentityApplicationService {

    PassengerIdentityStatusResponse getMyStatus(UUID userAccountId);

    /** Submit CCCD front and back photos for counter verification. */
    PassengerIdentityStatusResponse submit(
            UUID userAccountId, String idNumber, MultipartFile photoFront, MultipartFile photoBack);
}
