package vn.unipass.service.impl;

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

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PassengerProfileServiceImpl implements PassengerProfileService {

    PassengerRepository passengerRepository;
    SystemLogService systemLogService;

    @Override
    @Transactional
    public void updateDateOfBirth(UUID userAccountId, LocalDate dateOfBirth) {
        log.info("[PassengerProfileService.updateDateOfBirth] user {}", userAccountId);
        if (dateOfBirth == null) {
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        Passenger passenger = passengerRepository.findByUserAccountId(userAccountId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        passenger.setDateOfBirth(dateOfBirth);
        passenger.setUpdatedBy(userAccountId);
        passengerRepository.save(passenger);
        systemLogService.log("PassengerProfileService", "updateDateOfBirth", "INFO", "passenger=" + passenger.getPassengerId());
    }
}
