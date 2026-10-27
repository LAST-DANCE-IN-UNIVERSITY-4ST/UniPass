package vn.unipass.service.calculator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

class CatalogPageSupportTest {

    @Test
    void U1_size50_isAccepted() {
        // UNI-51 Q5b
        CatalogPageSupport.validatePageSize(1, 50);
    }

    @Test
    void U2_size51_throwsInvalidKey() {
        // UNI-51 Q5b
        AppException ex = assertThrows(AppException.class, () -> CatalogPageSupport.validatePageSize(1, 51));
        assertEquals(ErrorCode.INVALID_KEY, ex.getErrorCode());
    }

    @Test
    void U3_slice_page1_size10_of25() {
        // UNI-51 Q3 PageResponse
        List<Integer> all = IntStream.rangeClosed(1, 25).boxed().toList();
        PageResponse<Integer> page = CatalogPageSupport.slice(all, 1, 10);
        assertEquals(10, page.getItems().size());
        assertEquals(25, page.getTotalElements());
        assertEquals(3, page.getTotalPages());
        assertEquals(1, page.getPage());
        assertEquals(10, page.getSize());
    }

    @Test
    void U4_blankQuery_matchesAll() {
        // UNI-51 Q3
        assertTrue(CatalogPageSupport.matchesQuery("", "BUS_01", "Bus"));
        assertTrue(CatalogPageSupport.matchesQuery(null, "BUS_01"));
    }

    @Test
    void U5_routeFilter_isCaseInsensitiveContains() {
        // UNI-51 Q3
        assertTrue(CatalogPageSupport.matchesQuery("metro", "METRO_2A", "Cat Linh"));
        assertFalse(CatalogPageSupport.matchesQuery("metro", "BUS_01", "Bus demo"));
    }

    @Test
    void U6_variantFilter_matchesCodeOrName_notSeq() {
        // UNI-51 Q7 a — q matches stopCode/stopName only (seq is not a search field)
        assertTrue(CatalogPageSupport.matchesQuery("La", "M2A_02", "La Thành"));
        assertFalse(CatalogPageSupport.matchesQuery("SeqOnly", "M2A_01", "Cát Linh"));
    }
}
