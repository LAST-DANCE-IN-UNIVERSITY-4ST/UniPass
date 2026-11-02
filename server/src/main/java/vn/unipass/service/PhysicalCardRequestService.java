package vn.unipass.service;

import org.springframework.web.multipart.MultipartFile;
import vn.unipass.dto.request.card.SubmitPhysicalCardRequestRequest;
import vn.unipass.dto.response.card.PhysicalCardRequestResponse;

/**
 * Accepts a physical card request from a passenger who does not use the app: no login needed (srs-06 UP-SALE-06, 07).
 * Source: docs/database/06-ticket-sales.md §4.6; UNI-32 Q3(2), Q4.
 */
public interface PhysicalCardRequestService {

    /**
     * Submits one request at SUBMITTED. DeliveryAddress is required when deliveryMethod is COURIER
     * (DELIVERY_ADDRESS_REQUIRED). Does not approve, produce, ship or activate the card — out of this task's scope.
     */
    PhysicalCardRequestResponse submit(SubmitPhysicalCardRequestRequest request, MultipartFile photoFront, MultipartFile photoBack,
            MultipartFile portrait);
}
