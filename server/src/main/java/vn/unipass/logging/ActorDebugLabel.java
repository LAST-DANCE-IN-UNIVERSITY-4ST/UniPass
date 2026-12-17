package vn.unipass.logging;

import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Component;
import vn.unipass.entity.Passenger;
import vn.unipass.entity.Staff;
import vn.unipass.entity.UserAccount;
import vn.unipass.enums.UserType;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.repository.StaffRepository;
import vn.unipass.repository.UserAccountRepository;
import vn.unipass.security.AuthenticatedUser;
import vn.unipass.service.CurrentUserService;

/** The signed-in person's name and account, placed on every debug line. */
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ActorDebugLabel {

    CurrentUserService currentUserService;
    UserAccountRepository userAccountRepository;
    StaffRepository staffRepository;
    PassengerRepository passengerRepository;

    public String line() {
        try {
            Optional<AuthenticatedUser> current = currentUserService.currentUser();
            if (current.isEmpty()) {
                return "Người thực hiện: (chưa đăng nhập)";
            }
            AuthenticatedUser user = current.get();
            UUID id = user.userAccountId();
            String login = userAccountRepository.findById(id).map(UserAccount::getLoginIdentifier).orElse("");
            String name = fullName(user.userType(), id);
            return "Người thực hiện: " + (name.isBlank() ? "(chưa có họ tên)" : name)
                    + " | userType=" + user.userType()
                    + " | userAccountId=" + id
                    + " | login=" + login;
        } catch (RuntimeException exception) {
            return "Người thực hiện: (không đọc được tên: " + exception.getClass().getSimpleName() + ")";
        }
    }

    private String fullName(UserType userType, UUID id) {
        if (userType == UserType.STAFF) {
            return staffRepository.findById(id).map(Staff::getFullName).orElse("");
        }
        return passengerRepository.findByUserAccountId(id).map(Passenger::getFullName).orElse("");
    }
}
