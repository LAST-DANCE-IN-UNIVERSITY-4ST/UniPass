package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UNI-91 TEST.md U15 and U16: keep the journeys no other journey beats on minutes, fare and transfers (SPECS 1.14). */
class JourneyParetoFilterTest {

    private record Item(String name, int minutes, long fareVnd, int transfers) {
    }

    private static List<Item> filter(List<Item> items) {
        return JourneyParetoFilter.filter(items, Item::minutes, Item::fareVnd, Item::transfers);
    }

    @Test
    @DisplayName("U15: (40 min, 15,000, 1) and (55, 9,000, 0) are kept, (60, 16,000, 2) is beaten on all three and dropped")
    void dominatedIsDropped() {
        Item a = new Item("A", 40, 15_000, 1);
        Item b = new Item("B", 55, 9_000, 0);
        Item c = new Item("C", 60, 16_000, 2);
        assertThat(filter(List.of(c, a, b))).containsExactly(a, b); // original order kept
    }

    @Test
    @DisplayName("U16: two journeys with the same three numbers keep only the first")
    void equalTriplesKeepOne() {
        Item first = new Item("first", 30, 5_000, 1);
        Item second = new Item("second", 30, 5_000, 1);
        assertThat(filter(List.of(first, second))).containsExactly(first);
    }

    @Test
    @DisplayName("Q33: with the fare equal for all (a pass makes it 0) the fastest with fewest transfers beats the others")
    void equalFareLeavesTimeAndTransfers() {
        Item metro = new Item("metro", 22, 0, 1);
        Item bus = new Item("bus", 32, 0, 1);
        assertThat(filter(List.of(bus, metro))).containsExactly(metro);
    }

    @Test
    @DisplayName("a journey better on one count only is kept")
    void betterOnOneCountIsKept() {
        Item fast = new Item("fast", 20, 20_000, 1);
        Item cheap = new Item("cheap", 40, 5_000, 1);
        Item fewTransfers = new Item("direct", 45, 8_000, 0);
        assertThat(filter(List.of(fast, cheap, fewTransfers))).containsExactlyInAnyOrder(fast, cheap, fewTransfers);
    }
}
