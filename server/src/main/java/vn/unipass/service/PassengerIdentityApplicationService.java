package vn.unipass.service;

import java.util.List;
import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.dto.response.clearing.DownloadedEvidence;
import vn.unipass.dto.response.identity.PassengerIdentityApplicationResponse;
import vn.unipass.dto.response.identity.PassengerIdentityStatusResponse;

/** Passenger submits ID photo for counter verification. Source: UNI-103 Q1, Q5, Q7. */
public interface PassengerIdentityApplicationService {

    PassengerIdentityStatusResponse getMyStatus(UUID userAccountId);

    /** History of the caller's identity applications (newest first). */
    List<PassengerIdentityApplicationResponse> listMyApplications(UUID userAccountId);

    /** Caller must own the identity row. side: front | back. */
    DownloadedEvidence downloadMyPhoto(UUID userAccountId, Long passengerIdentityId, String side);

    /** Submit CCCD front and back photos; a card under 60 is approved by eKYC at once, a card of a rider aged 60 or more waits for staff. */
    PassengerIdentityStatusResponse submit(
            UUID userAccountId, String idNumber, MultipartFile photoFront, MultipartFile photoBack);
}
