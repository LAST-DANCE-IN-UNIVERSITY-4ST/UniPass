package vn.unipass.domain.ride;

import java.time.LocalDate;
import java.util.List;

/** Column filters on the staff exceptions table (dashboard tab Ngoại lệ). Empty lists mean no filter on that column. */
public record StaffExceptionColumnFilter(
        List<String> kinds,
        List<String> routeCodes,
        List<String> stopNames,
        List<String> details,
        List<LocalDate> businessDates,
        LocalDate occurredFrom,
        LocalDate occurredTo) {

    public static final String EMPTY_VALUE = "__EMPTY__";

    public static StaffExceptionColumnFilter empty() {
        return new StaffExceptionColumnFilter(List.of(), List.of(), List.of(), List.of(), List.of(), null, null);
    }
}