package vn.unipass.service;

import java.util.List;
import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.dto.response.clearing.DownloadedEvidence;

/**
 * Face photos kept as evidence of a fare concession application, the portrait staff see on the AFC screen, and the ID portrait
 * staff compare by eye. The photos are stored, not matched by software. Source: UNI-90 (answers of 16/11/2026, jobs 1 to 3).
 */
public interface PassengerFacePhotoService {

    /** Stores 1 to 3 face photos as evidence of the rider's own pending application; returns how many were stored. */
    int saveApplicationPhotos(UUID userAccountId, UUID passengerEntitlementId, List<MultipartFile> photos);

    /** The front or back photo of the rider's approved citizen ID, for the staff who review an application. */
    DownloadedEvidence downloadIdPhoto(UUID passengerEntitlementId, String side, UUID reviewerUserAccountId);

    /** One face photo of an approved concession, for the staff at the gate who check the person who tapped. */
    DownloadedEvidence downloadGatePortrait(UUID passengerEntitlementId, Long evidenceId);
}
