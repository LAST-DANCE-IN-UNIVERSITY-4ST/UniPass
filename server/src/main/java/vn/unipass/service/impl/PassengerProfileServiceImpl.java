package vn.unipass.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.request.passenger.UpdatePassengerProfileRequest;
import vn.unipass.dto.response.passenger.PassengerProfileResponse;
import vn.unipass.entity.Passenger;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.PassengerProfileMapper;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.security.PhoneEncryptor;
import vn.unipass.security.PhoneHasher;
import vn.unipass.service.PassengerProfileService;
import vn.unipass.service.SystemLogService;

/**
 * Self-serve DOB once only; AUTO_DOB concessions require verified identity (03 §4.1 table).
 * Source: docs/database/03-passenger-identity-entitlement.md §4.1, §6.1.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PassengerProfileServiceImpl implements PassengerProfileService {

    private static final int MAX_AGE_YEARS = 120;

    PassengerRepository passengerRepository;
    PassengerProfileMapper passengerProfileMapper;
    PhoneEncryptor phoneEncryptor;
    PhoneHasher phoneHasher;
    SystemLogService systemLogService;
    Clock clock;

    // Reads the passenger's own profile with the phone masked. Source: UNI-90 profile screen.
    @Override
    @Transactional(readOnly = true)
    public PassengerProfileResponse getProfile(UUID userAccountId) {
        log.info("[PassengerProfileService.getProfile] user {}", userAccountId);
        return toResponse(requirePassenger(userAccountId));
    }

    // Adds, changes or removes the fields the citizen ID does not own; the date of birth is accepted once. Source: UNI-90 profile
    // screen; docs/database/03-passenger-identity-entitlement.md §4.1 (DOB locked, PhoneNumberEnc, PhoneHash).
    @Override
    @Transactional
    public PassengerProfileResponse updateProfile(UUID userAccountId, UpdatePassengerProfileRequest request) {
        log.info("[PassengerProfileService.updateProfile] user {}", userAccountId);
        if (request.getDateOfBirth() == null && request.getGender() == null && request.getPhoneNumber() == null
                && request.getPreferredLanguage() == null) {
            throw new AppException(ErrorCode.PROFILE_NOTHING_TO_UPDATE);
        }
        Passenger passenger = requirePassenger(userAccountId);
        if (request.getDateOfBirth() != null) {
            applyDateOfBirth(passenger, request.getDateOfBirth());
        }
        if (request.getGender() != null) {
            passenger.setGender(request.getGender().isBlank() ? null : request.getGender());
        }
        if (request.getPhoneNumber() != null) {
            if (request.getPhoneNumber().isBlank()) {
                passenger.setPhoneNumberEnc(null);
                passenger.setPhoneHash(null);
            } else {
                String phone = request.getPhoneNumber().strip();
                passenger.setPhoneNumberEnc(phoneEncryptor.encrypt(phone));
                passenger.setPhoneHash(phoneHasher.hash(phone));
            }
        }
        if (request.getPreferredLanguage() != null && !request.getPreferredLanguage().isBlank()) {
            passenger.setPreferredLanguage(request.getPreferredLanguage());
        }
        passenger.setUpdatedBy(userAccountId);
        passengerRepository.save(passenger);
        systemLogService.log("PassengerProfileService", "updateProfile", "INFO", "passenger=" + passenger.getPassengerId());
        return toResponse(passenger);
    }

    private void applyDateOfBirth(Passenger passenger, LocalDate dateOfBirth) {
        LocalDate today = LocalDate.now(clock);
        if (!dateOfBirth.isBefore(today) || dateOfBirth.isBefore(today.minusYears(MAX_AGE_YEARS))) {
            throw new AppException(ErrorCode.DATE_OF_BIRTH_INVALID);
        }
        if (passenger.getDateOfBirth() != null) {
            log.warn("[PassengerProfileService.updateProfile] DOB already set for passenger {}", passenger.getPassengerId());
            throw new AppException(ErrorCode.DATE_OF_BIRTH_LOCKED);
        }
        passenger.setDateOfBirth(dateOfBirth);
    }

    private Passenger requirePassenger(UUID userAccountId) {
        return passengerRepository.findByUserAccountId(userAccountId).orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }

    // Everything but the last 3 digits of the phone is hidden; a passenger without a phone has none to show.
    private PassengerProfileResponse toResponse(Passenger passenger) {
        String masked = null;
        if (passenger.getPhoneNumberEnc() != null) {
            String phone = phoneEncryptor.decrypt(passenger.getPhoneNumberEnc());
            int keep = Math.min(3, phone.length());
            masked = "*".repeat(phone.length() - keep) + phone.substring(phone.length() - keep);
        }
        return passengerProfileMapper.toResponse(passenger, masked);
    }
}
