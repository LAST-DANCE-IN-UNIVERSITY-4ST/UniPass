package vn.unipass.clearing.adapter.web.mapper;

import vn.unipass.clearing.adapter.web.dto.request.PassengerProfileRequest;
import vn.unipass.clearing.adapter.web.dto.request.RegistrationMethodDto;
import vn.unipass.clearing.adapter.web.dto.response.CurrentUserResponse;
import vn.unipass.clearing.adapter.web.dto.response.PassengerProfileResponse;
import vn.unipass.clearing.adapter.web.dto.response.SignInResponse;
import vn.unipass.clearing.api.AuthenticatedUser;
import vn.unipass.clearing.application.port.AccessTokenIssuer.AccessToken;
import vn.unipass.clearing.application.usecase.SavePassengerProfile.ProfileForm;
import vn.unipass.clearing.application.usecase.SignInResult;
import vn.unipass.clearing.domain.model.Gender;
import vn.unipass.clearing.domain.model.PassengerProfile;
import vn.unipass.clearing.domain.model.RegistrationMethod;

/** Converts between HTTP records and use-case types; no rule lives here. Source: rule unipass-spring-boot (Web). */
public final class AuthWebMapper {

    private AuthWebMapper() {
    }

    /** OTP required or signed in. Source: SPECS P10, Q-A13.2. */
    public static SignInResponse toResponse(SignInResult result) {
        return switch (result) {
            case SignInResult.OtpRequired r -> SignInResponse.otpRequired(r.otpExpiresAt());
            case SignInResult.SignedIn s -> toResponse(s.token());
        };
    }

    /** Signed in with this token. Source: UP-IAM-14. */
    public static SignInResponse toResponse(AccessToken token) {
        return SignInResponse.signedIn(token.value(), token.expiresAt());
    }

    /** The signed-in user. Source: SPECS B36. */
    public static CurrentUserResponse toResponse(AuthenticatedUser user) {
        Integer organizationId = user.organizationId().isPresent() ? user.organizationId().getAsInt() : null;
        return new CurrentUserResponse(user.accountId(), user.userType(), user.roleCodes(), organizationId);
    }

    /** JSON method to domain method. Source: Q-A39. */
    public static RegistrationMethod toDomain(RegistrationMethodDto method) {
        return RegistrationMethod.valueOf(method.name());
    }

    /** Profile form body to use-case input. Source: Q-A41. */
    public static ProfileForm toDomain(PassengerProfileRequest request) {
        return new ProfileForm(request.fullName(), request.dateOfBirth(), request.gender(), request.preferredLanguage());
    }

    /** Profile to response. Source: Q-A41, Q-A49. */
    public static PassengerProfileResponse toResponse(PassengerProfile p) {
        return new PassengerProfileResponse(p.passengerId(), p.fullName(), p.dateOfBirth().orElse(null),
                p.gender().map(Gender::name).orElse(null), p.preferredLanguage(), p.email().orElse(null),
                p.phoneE164().orElse(null), p.verificationLevel().name());
    }
}
