package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.clearing.DownloadedEvidence;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.PassengerFacePhotoService;

@Tag(name = "Passenger", description = "Face photos kept as concession evidence, the gate portrait and the ID portrait for review staff (UNI-90).")
@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PassengerFacePhotoController {

    PassengerFacePhotoService passengerFacePhotoService;
    CurrentUserService currentUserService;

    @Operation(summary = "Add face photos to my pending or approved concession application", description = "1 to 3 JPEG or PNG images, 5 MB each, sent as the parts named photos. Stored as FACE_PHOTO evidence of the application.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Photos stored; data is how many."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "The application is not the caller's."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The application was rejected.")
    })
    @PostMapping(value = "/passengers/me/entitlements/{passengerEntitlementId}/face-photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Integer> upload(@PathVariable UUID passengerEntitlementId, @RequestPart("photos") List<MultipartFile> photos) {
        return ApiResponse.success(ResponseMessage.FACE_PHOTOS_SAVED,
                passengerFacePhotoService.saveApplicationPhotos(currentUserService.currentUserId(), passengerEntitlementId, photos));
    }

    @Operation(summary = "Portrait of an approved concession rider, for the gate screen", description = "Needs GATE:TAP. Only a face photo of an approved concession.")
    @PreAuthorize("hasAuthority('GATE:TAP')")
    @GetMapping("/afc/portraits/{passengerEntitlementId}/{evidenceId}")
    public ResponseEntity<Resource> gatePortrait(@PathVariable UUID passengerEntitlementId, @PathVariable Long evidenceId) {
        return image(passengerFacePhotoService.downloadGatePortrait(passengerEntitlementId, evidenceId));
    }

    @Operation(summary = "Download the citizen ID photo of the rider behind an application", description = "Needs ENTITLEMENT:REVIEW. side is front or back. Only while the application is PENDING (404 EVIDENCE_NOT_FOUND otherwise); every download is written to tblSystemLog. UNI-97 SPECS §4.18 Q135.")
    @PreAuthorize("hasAuthority('ENTITLEMENT:REVIEW')")
    @GetMapping("/entitlements/{passengerEntitlementId}/id-photo/{side}")
    public ResponseEntity<Resource> downloadId(@PathVariable UUID passengerEntitlementId, @PathVariable String side) {
        return image(passengerFacePhotoService.downloadIdPhoto(passengerEntitlementId, side, currentUserService.currentUserId()));
    }

    private static ResponseEntity<Resource> image(DownloadedEvidence evidence) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(evidence.contentType()))
                .contentLength(evidence.sizeBytes())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + evidence.fileName() + "\"")
                .body(evidence.resource());
    }
}
