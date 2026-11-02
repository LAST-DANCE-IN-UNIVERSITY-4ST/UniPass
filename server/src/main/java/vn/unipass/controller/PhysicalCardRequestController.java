package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.request.card.SubmitPhysicalCardRequestRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.card.PhysicalCardRequestResponse;
import vn.unipass.service.PhysicalCardRequestService;

@Tag(name = "PhysicalCardRequest", description = "Thu (Collect): submit a request for a physical chip card. No app or login needed.")
@RestController
@RequestMapping("/physical-card-requests")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PhysicalCardRequestController {

    PhysicalCardRequestService physicalCardRequestService;

    @Operation(summary = "Submit a physical card request",
            description = "Public, no login (srs-06 UP-SALE-06, 07): a passenger who does not use the app registers for a chip card. "
                    + "The \"data\" part carries the fields; photoFront, photoBack and portrait are the three uploaded photos. "
                    + "deliveryAddress is required when deliveryMethod is COURIER. Only writes the request at SUBMITTED; approval and "
                    + "production are out of this task's scope. Source: docs/database/06-ticket-sales.md §4.6.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "The request, at SUBMITTED."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
                    description = "A required field is missing, deliveryMethod is COURIER with no deliveryAddress (DELIVERY_ADDRESS_REQUIRED), "
                            + "or a photo part is not a real JPEG or PNG (INVALID_PHOTO_FORMAT).")
    })
    @SecurityRequirements
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<PhysicalCardRequestResponse> submit(
            @Valid @RequestPart("data") SubmitPhysicalCardRequestRequest request,
            @RequestPart("photoFront") MultipartFile photoFront,
            @RequestPart("photoBack") MultipartFile photoBack,
            @RequestPart("portrait") MultipartFile portrait) {
        PhysicalCardRequestResponse response = physicalCardRequestService.submit(request, photoFront, photoBack, portrait);
        return ApiResponse.<PhysicalCardRequestResponse>builder()
                .code(HttpStatus.CREATED.value())
                .message(ResponseMessage.SUBMIT_PHYSICAL_CARD_REQUEST_SUCCESS.getMessage())
                .data(response)
                .build();
    }
}
