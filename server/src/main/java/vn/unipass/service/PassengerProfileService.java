package vn.unipass.service;

import java.time.LocalDate;
import java.util.UUID;

public interface PassengerProfileService {

    void updateDateOfBirth(UUID userAccountId, LocalDate dateOfBirth);
}
