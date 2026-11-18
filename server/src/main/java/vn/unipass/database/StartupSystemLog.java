package vn.unipass.database;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import vn.unipass.service.SystemLogService;

/** One line when the API process is up, so the log viewer shows a start as well as later errors. */
@Component
@Order
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class StartupSystemLog implements ApplicationRunner {

    SystemLogService systemLogService;

    @Override
    public void run(ApplicationArguments args) {
        systemLogService.log("System", "start", "INFO", "UniPass API is up");
    }
}
