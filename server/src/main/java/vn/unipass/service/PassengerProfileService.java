package vn.unipass.service;

import java.util.UUID;
import vn.unipass.dto.request.passenger.UpdatePassengerProfileRequest;
import vn.unipass.dto.response.passenger.PassengerProfileResponse;

/** The passenger's own profile: read it, add, change or remove the fields the citizen ID does not own. Source: UNI-90 profile screen. */
public interface PassengerProfileService {

    /** The profile of the logged-in passenger, phone masked. USER_NOT_FOUND when the account has no passenger. */
    PassengerProfileResponse getProfile(UUID userAccountId);

    /**
     * Applies the fields that are present. DATE_OF_BIRTH_LOCKED when the date is already set, DATE_OF_BIRTH_INVALID when it is not a
     * real past date, PROFILE_NOTHING_TO_UPDATE when no field is sent. Returns the profile after the change.
     */
    PassengerProfileResponse updateProfile(UUID userAccountId, UpdatePassengerProfileRequest request);
}
