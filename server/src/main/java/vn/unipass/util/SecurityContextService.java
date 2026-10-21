package vn.unipass.util;

import java.util.UUID;
import org.springframework.stereotype.Service;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

@Service
public class SecurityContextService {

    public UUID getCurrentUserId() {
        return SecurityUtils.getCurrentUserId()
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHENTICATED));
    }

    public String getCurrentUsername() {
        return SecurityUtils.getCurrentUsername()
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHENTICATED));
    }
}
