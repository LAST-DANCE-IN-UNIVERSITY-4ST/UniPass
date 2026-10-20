package vn.unipass.clearing.adapter.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.clearing.adapter.persistence.UniqueViolations;
import vn.unipass.clearing.adapter.web.dto.request.ContactLinkRequest;
import vn.unipass.clearing.adapter.web.dto.request.ContactVerifyRequest;
import vn.unipass.clearing.adapter.web.dto.response.OtpSentResponse;
import vn.unipass.clearing.adapter.web.dto.response.PassengerProfileResponse;
import vn.unipass.clearing.adapter.web.mapper.AuthWebMapper;
import vn.unipass.clearing.api.AuthZ;
import vn.unipass.clearing.application.usecase.StartContactLink;
import vn.unipass.clearing.application.usecase.VerifyContactLink;
import vn.unipass.clearing.domain.error.ContactTaken;
import vn.unipass.clearing.domain.model.PassengerProfile;
import vn.unipass.config.OpenApiConfig;

/** Link the other sign-in method (email or phone) after signing in. Source: SPECS Q-A45..Q-A48. */
@RestController
@RequestMapping("/auth/me/contacts")
@Tag(name = "Passenger contacts", description = "Link a second sign-in method to the signed-in passenger")
public class PassengerContactController {

    private static final String PROBLEM_JSON = "application/problem+json";

    private final StartContactLink startLink;
    private final VerifyContactLink verifyLink;
    private final AuthZ authZ;

    /** Wires the two use cases and AuthZ. Source: rule unipass-spring-boot (Web). */
    public PassengerContactController(StartContactLink startLink, VerifyContactLink verifyLink, AuthZ authZ) {
        this.startLink = startLink;
        this.verifyLink = verifyLink;
        this.authZ = authZ;
    }

    /** Sends a LINK_CONTACT code to the new address. Source: Q-A47. */
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Start linking an email or phone",
            description = "Only the method the account lacks can be linked (one email and one phone, fixed once "
                    + "verified). The address must not belong to another account. A 6-digit code is sent to it.",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @ApiResponse(responseCode = "202", description = "Code sent; returns its expiry")
    @ApiResponse(responseCode = "400", description = "INVALID_EMAIL or INVALID_PHONE_NUMBER", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "TOKEN_INVALID or SESSION_REPLACED", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "NOT_A_PASSENGER", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "METHOD_ALREADY_LINKED or CONTACT_TAKEN", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "OTP_RESEND_TOO_SOON", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public OtpSentResponse start(@Valid @RequestBody ContactLinkRequest request) {
        return new OtpSentResponse(startLink.start(authZ.currentUser().accountId(),
                AuthWebMapper.toDomain(request.method()), request.identifier()));
    }

    /** Confirms the code; the address becomes a verified sign-in contact. Source: Q-A46, Q-A47. */
    @PostMapping("/verify")
    @Operation(summary = "Verify a linked email or phone",
            description = "The correct code links the address: the passenger can sign in with it, and a linked phone "
                    + "raises the verification level to PHONE_OTP. Returns the profile when one exists.",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @ApiResponse(responseCode = "200", description = "Linked; returns the updated profile")
    @ApiResponse(responseCode = "204", description = "Linked; no profile yet")
    @ApiResponse(responseCode = "400", description = "OTP_WRONG, OTP_EXPIRED or OTP_NOT_PENDING", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "TOKEN_INVALID or SESSION_REPLACED", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "NOT_A_PASSENGER", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "CONTACT_TAKEN: another account took the address meanwhile", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<PassengerProfileResponse> verify(@Valid @RequestBody ContactVerifyRequest request) {
        Optional<PassengerProfile> profile;
        try {
            profile = verifyLink.verify(authZ.currentUser().accountId(), AuthWebMapper.toDomain(request.method()),
                    request.code());
        } catch (DataIntegrityViolationException failure) {
            // Another account verified the same address between the check and the commit. Source: SPECS §4.12 (B47).
            if (UniqueViolations.isAddressTaken(failure)) {
                throw new ContactTaken();
            }
            throw failure;
        }
        return profile
                .map(p -> ResponseEntity.ok(AuthWebMapper.toResponse(p)))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
