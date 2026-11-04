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
import vn.unipass.entity.Passenger;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.PassengerRepository;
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
    SystemLogService systemLogService;
    Clock clock;

    @Override
    @Transactional
    public void updateDateOfBirth(UUID userAccountId, LocalDate dateOfBirth) {
        log.info("[PassengerProfileService.updateDateOfBirth] user {}", userAccountId);
        if (dateOfBirth == null) {
            throw new AppException(ErrorCode.DATE_OF_BIRTH_INVALID);
        }
        LocalDate today = LocalDate.now(clock);
        if (!dateOfBirth.isBefore(today) || dateOfBirth.isBefore(today.minusYears(MAX_AGE_YEARS))) {
            throw new AppException(ErrorCode.DATE_OF_BIRTH_INVALID);
        }
        Passenger passenger = passengerRepository.findByUserAccountId(userAccountId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        if (passenger.getDateOfBirth() != null) {
            log.warn("[PassengerProfileService.updateDateOfBirth] DOB already set for passenger {}",
                    passenger.getPassengerId());
            throw new AppException(ErrorCode.DATE_OF_BIRTH_LOCKED);
        }
        passenger.setDateOfBirth(dateOfBirth);
        passenger.setUpdatedBy(userAccountId);
        passengerRepository.save(passenger);
        systemLogService.log("PassengerProfileService", "updateDateOfBirth", "INFO",
                "passenger=" + passenger.getPassengerId());
    }
}
