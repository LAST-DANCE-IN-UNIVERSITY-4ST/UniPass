package vn.unipass.service.calculator;

import java.util.List;
import java.util.Locale;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * Validates catalog page params and slices a filtered list. Source: UNI-51 Q3, Q5, Q5b.
 */
public final class CatalogPageSupport {

    public static final int DEFAULT_PAGE = 1;
    public static final int DEFAULT_SIZE = 10;
    public static final int MAX_SIZE = 50;

    private CatalogPageSupport() {}

    /** Rejects page &lt; 1 or size outside 1..50 (UNI-51 Q5b). */
    public static void validatePageSize(int page, int size) {
        if (page < 1 || size < 1 || size > MAX_SIZE) {
            throw new AppException(ErrorCode.INVALID_KEY);
        }
    }

    /** Case-insensitive contains; blank query matches everything (UNI-51 Q3). */
    public static boolean matchesQuery(String query, String... fields) {
        if (query == null || query.isBlank()) {
            return true;
        }
        String needle = query.strip().toLowerCase(Locale.ROOT);
        for (String field : fields) {
            if (field != null && field.toLowerCase(Locale.ROOT).contains(needle)) {
                return true;
            }
        }
        return false;
    }

    /** 1-based page slice into {@link PageResponse}. */
    public static <T> PageResponse<T> slice(List<T> filtered, int page, int size) {
        validatePageSize(page, size);
        long total = filtered.size();
        int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
        int from = (page - 1) * size;
        List<T> items;
        if (from >= filtered.size()) {
            items = List.of();
        } else {
            int to = Math.min(from + size, filtered.size());
            items = List.copyOf(filtered.subList(from, to));
        }
        return PageResponse.<T>builder()
                .page(page)
                .size(size)
                .totalElements(total)
                .totalPages(totalPages)
                .items(items)
                .build();
    }
}
