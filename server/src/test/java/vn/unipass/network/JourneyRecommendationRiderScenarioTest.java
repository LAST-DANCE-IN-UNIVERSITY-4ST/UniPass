package vn.unipass.network;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import vn.unipass.dto.response.wallet.WalletBalanceResponse;
import vn.unipass.repository.StopRepository;
import vn.unipass.service.PassengerAccountService;
import vn.unipass.service.TicketLifecycle;
import vn.unipass.service.WalletService;

/**
 * UNI-91 TEST.md T11, T12, T13, T14, T15, T27: what a rider's own state changes in a recommendation: the Ring 1 waiver, a time pass, a low
 * wallet and an insufficient balance (SPECS 1.9, 1.15, Q12, Q18). The account, the pass and the balance come from stand-ins; the network,
 * the stops and the fare formula are the seeded ones. Nothing is written.
 */
class JourneyRecommendationRiderScenarioTest extends NetworkScenarioSupport {

    private static final String IN_WINDOW = "2026-11-16T10:00:00+07:00";
    private static final String AFTER_WINDOW = "2027-07-01T10:00:00+07:00";

    @MockitoBean
    private PassengerAccountService passengerAccountService;

    @MockitoBean
    private TicketLifecycle ticketLifecycle;

    @MockitoBean
    private WalletService walletService;

    @Autowired
    private StopRepository stopRepository;

    private final UUID account = UUID.randomUUID();

    @BeforeEach
    void guestByDefault() {
        when(passengerAccountService.findMyOpenAccountId()).thenReturn(Optional.empty());
    }

    private void rider(boolean pass, long balanceVnd) {
        when(passengerAccountService.findMyOpenAccountId()).thenReturn(Optional.of(account));
        when(ticketLifecycle.hasUsablePassReadOnly(eq(account), any())).thenReturn(pass);
        when(walletService.getBalance(account)).thenReturn(WalletBalanceResponse.builder().balanceVnd(balanceVnd).build());
    }

    private String recommend(String fromCode, String toCode, String departAt) throws Exception {
        int from = stopRepository.findByStopCode(fromCode).orElseThrow().getStopId();
        int to = stopRepository.findByStopCode(toCode).orElseThrow().getStopId();
        String body = "{\"origin\":{\"type\":\"STOP\",\"stopId\":" + from + "},\"destination\":{\"type\":\"STOP\",\"stopId\":" + to + "}"
                + (departAt == null ? "" : ",\"departAt\":\"" + departAt + "\"") + "}";
        return mvc.perform(post(API + "/journeys/recommend").contentType("application/json").cookie(new Cookie("XSRF-TOKEN", "t"))
                        .header("X-XSRF-TOKEN", "t").content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private static String ring1Bus(String departAt, RecommendCall call) throws Exception {
        return call.run("BUS_01_A_05", "BUS_01_A_09", departAt);
    }

    private interface RecommendCall {
        String run(String from, String to, String departAt) throws Exception;
    }

    @Test
    @DisplayName("T11: a subsidised bus ride from a Ring 1 stop to a Ring 1 stop on 16/11/2026 is free; the formula fare is still reported")
    void ring1BusRideIsFree() throws Exception {
        String json = ring1Bus(IN_WINDOW, this::recommend);

        List<Integer> fares = JsonPath.read(json, "$.data.journeys[*].legs[?(@.mode=='BUS' && @.routeCode=='01' && @.waivedRing1==true)].fareVnd");
        List<Integer> standard = JsonPath.read(json, "$.data.journeys[*].legs[?(@.mode=='BUS' && @.routeCode=='01' && @.waivedRing1==true)].standardFareVnd");
        assertThat(fares).isNotEmpty().containsOnly(0);
        assertThat(standard).isNotEmpty().allSatisfy(fare -> assertThat(fare).isPositive());
    }

    @Test
    @DisplayName("T12: the same ride after 30/06/2027 is not free; a metro ride is never waived")
    void outsideTheWaiverTheFareIsPaid() throws Exception {
        String later = ring1Bus(AFTER_WINDOW, this::recommend);
        String metro = recommend("METRO_2A_cat-linh", "METRO_2A_yen-nghia", IN_WINDOW);

        assertThat(JsonPath.<List<Boolean>>read(later, "$.data.journeys[*].legs[?(@.mode=='BUS' && @.routeCode=='01')].waivedRing1")).isNotEmpty().containsOnly(false);
        List<Integer> paid = JsonPath.read(later, "$.data.journeys[*].legs[?(@.mode=='BUS' && @.routeCode=='01')].fareVnd");
        List<Integer> standard = JsonPath.read(later, "$.data.journeys[*].legs[?(@.mode=='BUS' && @.routeCode=='01')].standardFareVnd");
        assertThat(paid).containsExactlyElementsOf(standard);
        assertThat(JsonPath.<List<Integer>>read(metro, "$.data.journeys[*].legs[?(@.mode=='METRO')].fareVnd")).contains(18625);
        assertThat(JsonPath.<List<Boolean>>read(metro, "$.data.journeys[*].legs[?(@.mode=='METRO')].waivedRing1")).containsOnly(false);
    }

    @Test
    @DisplayName("T13 T14: a rider with a usable pass sees 0 on every ride and the formula fare beside it; the pass is read, never marked expired")
    void aPassCoversTheRides() throws Exception {
        rider(true, 500_000);

        String json = recommend("METRO_2A_cat-linh", "METRO_2A_yen-nghia", IN_WINDOW);

        assertThat(JsonPath.<Boolean>read(json, "$.data.hasPass")).isTrue();
        assertThat(JsonPath.<List<Integer>>read(json, "$.data.journeys[*].legs[?(@.mode=='METRO')].fareVnd")).isNotEmpty().containsOnly(0);
        assertThat(JsonPath.<List<Integer>>read(json, "$.data.journeys[*].legs[?(@.mode=='METRO')].standardFareVnd")).contains(18625);
        assertThat(JsonPath.<List<Boolean>>read(json, "$.data.journeys[*].legs[?(@.mode=='METRO')].coveredByPass")).containsOnly(true);
        assertThat(JsonPath.<Integer>read(json, "$.data.journeys[0].totalFareVnd")).isZero();
        verify(ticketLifecycle, never()).isUsable(any(), any());
    }

    @Test
    @DisplayName("T14: a rider whose pass is not usable pays the formula fare and hasPass is false")
    void noUsablePassMeansNoCover() throws Exception {
        rider(false, 500_000);

        String json = recommend("METRO_2A_cat-linh", "METRO_2A_yen-nghia", IN_WINDOW);

        assertThat(JsonPath.<Boolean>read(json, "$.data.hasPass")).isFalse();
        assertThat(JsonPath.<List<Integer>>read(json, "$.data.journeys[*].legs[?(@.mode=='METRO')].fareVnd")).contains(18625);
    }

    @Test
    @DisplayName("T15: a balance of 19,999 VND is a low wallet, 20,000 is not (the limit of Q18)")
    void theLowWalletLimitIsTwentyThousand() throws Exception {
        rider(false, 19_999);
        assertThat(JsonPath.<Boolean>read(recommend("METRO_2A_cat-linh", "METRO_2A_yen-nghia", IN_WINDOW), "$.data.lowWallet")).isTrue();

        rider(false, 20_000);
        assertThat(JsonPath.<Boolean>read(recommend("METRO_2A_cat-linh", "METRO_2A_yen-nghia", IN_WINDOW), "$.data.lowWallet")).isFalse();
    }

    @Test
    @DisplayName("T27: a balance of 10,000 against a fare of 18,625 warns (insufficientBalance) and still answers; a guest gets no warning")
    void anInsufficientBalanceIsAWarningNotABlock() throws Exception {
        rider(false, 10_000);
        String json = recommend("METRO_2A_cat-linh", "METRO_2A_yen-nghia", IN_WINDOW);

        assertThat(JsonPath.<List<Boolean>>read(json, "$.data.journeys[?(@.totalFareVnd==18625)].insufficientBalance")).isNotEmpty().containsOnly(true);

        when(passengerAccountService.findMyOpenAccountId()).thenReturn(Optional.empty());
        String guest = recommend("METRO_2A_cat-linh", "METRO_2A_yen-nghia", IN_WINDOW);
        assertThat(JsonPath.<List<Boolean>>read(guest, "$.data.journeys[*].insufficientBalance")).containsOnly(false);
        assertThat(JsonPath.<Boolean>read(guest, "$.data.hasPass")).isFalse();
        assertThat(JsonPath.<Boolean>read(guest, "$.data.lowWallet")).isFalse();
    }
}
