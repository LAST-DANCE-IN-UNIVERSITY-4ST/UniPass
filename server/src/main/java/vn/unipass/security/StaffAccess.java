package vn.unipass.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import vn.unipass.enums.UserType;

/** True when the session principal is a staff account. Passengers have no authority list that means "any staff". */
@Component("staffAccess")
public class StaffAccess {

    public boolean isStaff() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null
                && authentication.getPrincipal() instanceof AuthenticatedUser user
                && user.userType() == UserType.STAFF;
    }
}
