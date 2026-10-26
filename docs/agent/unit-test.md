# UniPass agent — unit tests from behavior

Use this whenever a gate designs or writes a test: step 2 lists the behaviors, step 4 encodes them. It sits under `docs/agent/orchestrator.md`. The gate table there still decides when a test file may be written or run.

Skill: `unipass-unit-test`. Framework detail stays in the one framework rule the plan names (`unipass-nextjs`, `unipass-fastapi`, `unipass-spring-boot`).

## 1. The rule

A test states what the business rule promises. It does not record what the code happens to return.

| Behavior test (do) | Result test (do not) |
|---|---|
| Expected value is copied from `SPECS.md`, `TEST.md`, or a `docs/database/` section, and the test cites it | Expected value is whatever the code printed on the first run |
| Calls the public function, service method, route, or screen | Calls a private helper or reads a private field |
| Asserts an observable outcome: returned value, domain error, state in a fake repository, HTTP status and body, accessible text | Asserts which internal methods ran, in what order, how many times |
| Still passes after a refactor that keeps the behavior | Breaks when a helper is renamed or split |
| Fails when the business rule breaks | Recomputes the formula inside the test, so it agrees with any bug |
| One behavior per test, named after the behavior | One test per method, named after the method |

Two questions decide every test:

1. **Would this test fail if the business rule were broken?** Name the bug it catches. If you cannot, the test is not worth keeping.
2. **Would this test still pass if the code were restructured without changing the rule?** If not, it is coupled to the implementation. Move the assertion to the public outcome.

## 2. Where the expected value comes from (the oracle)

Every expected literal has a source a human can check without reading the production code.

Allowed sources, in order:

1. A cell of `TEST.md` (cite the T-id or U-id).
2. A sentence in `SPECS.md` (cite the section).
3. A section of `docs/database/` (cite the file and section), for example the three mandatory figures in `docs/database/00-danh-gia-va-pham-vi.md` §5.
4. A human answer recorded in the `SPECS.md` Questions table (cite the Q-id).

Forbidden sources:

- Running the code and pasting the output.
- A snapshot or golden file produced by the code (`toMatchSnapshot`, `toMatchInlineSnapshot`, approval files).
- Re-implementing the formula in the test: `expected = 8000 + 850 * km` agrees with the code even when both are wrong. Write the literal `8_595` and cite where it is stated.
- A number you derived from your own reading of a regulation that the spec does not state.

If a behavior needs a number no allowed source gives, do not write that test. At step 2, add a question to `SPECS.md` and go back to step 1. At step 4, stop and ask; do not pick the number.

A worked number may be written as arithmetic only when the spec itself states that arithmetic, and the comment cites it. Example: the P0 doc states `release = hold − (3.000 + 450×6)`, so a test may show that expression next to the literal.

## 3. From spec to behaviors (step 2)

Derive cases from the spec text, never from the code (there is no code yet at step 2, and that is the point).

For each rule in `SPECS.md` §1, walk this list and keep only what the spec actually states:

| Technique | Ask | UniPass example (only if the spec states it) |
|---|---|---|
| Happy path | What does the rule promise in the normal case? | Metro station 1 → 2 on line 2A costs 8.595 (P0 §5.1) |
| Partitions | Which inputs must be treated differently? | Electronic bus vs cash bus; pass ticket vs pay-per-ride |
| Boundaries | Where does the result change? Is the edge inside or outside? | Age **from** 60 is free; 59 is not (P0 §1: "từ 60") |
| State transitions | Which events change state, and which sequences are legal? | Tap-in → `FARE_HOLD`; tap-out → `FARE_RELEASE` of the surplus; no tap-out → release 0 (P0 §5.2) |
| Invariants | What must always hold? | DTi lines sum to the ticket price: 216.585 + 83.415 = 300.000 (P0 §5.3) |
| Rejections | Which inputs or states must be refused, with which domain error? | Second `ACTIVE` card on one account is refused; the first stays active |
| Roles | Who may and may not do it? | Maker cannot approve their own settlement (P0 §4) |
| Money and units | Integer VND, metres, rounding direction stated by the spec | Cash bus 1 km = 4.000 (rounded **up** to the thousand, P0 §2 and §4) |

A boundary whose side is not stated is a question, not a test. Example: the Ring Road 1 free-fare window "01/07/2026–30/06/2027" does not say whether a boarding at 00:00 on 01/07/2027 is free. Ask.

Write each behavior as one row in `TEST.md` → **Unit behaviors**:

```markdown
## Unit behaviors

Designed at step 2 from the spec. Encoded and run at step 4.

| Id | Spec section | Given | When | Then (observable) | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | P0 §5.2 | electronic bus, 6 km ride, route end simulated per spec | rider taps in | account shows FARE_HOLD equal to the fare to end of route | P0 §5.2 | hold computed on ridden distance instead of route end |
| U2 | P0 §5.2 | U1 held, rider never taps out | the ride is closed | FARE_RELEASE is 0 and the held amount stays | P0 §5.2 | refund issued without tap-out |
```

- **Then** names something a caller can see. "calls `ledger.save`" is not observable; "the ledger shows one `FARE_RELEASE` of N" is.
- **Oracle** is the source of every number in the row.
- **Catches** is the concrete bug the test detects. A row with an empty Catches cell is removed.

`TEST.md` Generated cases (T-ids) are the scenario tests. Unit behaviors (U-ids) are the smaller rules underneath them. Do not duplicate a T-row as a U-row with the same input.

## 4. Writing the tests (step 4)

Only after `approve 3`, and only in the test files named in `PLAN.md`.

### Shape

- One test, one behavior, one U-id or T-id. The name carries the id and the behavior: `test_u2_no_tap_out_releases_nothing`, `noTapOut_releasesNothing` with `@DisplayName("U2 ...")`.
- Given / When / Then in that order, separated by a blank line. Do not interleave asserts with the action.
- Straight-line code. No `if`, loop, or try/except in a test body. A table of inputs uses the framework's parameterization, with an id per row naming the partition.
- Literal expected values with a short citation comment: `assert fare == 8_595  # P0 §5.1`.
- DAMP over DRY: a reader sees the inputs that matter inside the test. A helper may build a valid object, but the value under test is written in the test.
- A failure message names the rule, expected, and actual. Prefer the framework's rich assertion over a bare boolean.

### Call the public surface

| Layer | Call | Assert |
|---|---|---|
| Calculator (Java) / domain (Python) | the value type or `XxxCalculator` and its business method. No Spring | returned value or `AppException` |
| Service | the `XxxServiceImpl` method with in-memory fakes of its repositories and a fixed clock | returned DTO, `AppException`, and the state left in the fakes |
| HTTP | `TestClient` / `MockMvc` against the route | status and the integer field in the body |
| Screen | rendered component via Testing Library, or the page via Playwright | accessible text, role, and URL |

Do not test a private function (`_round_up_thousand`) directly. Test the public behavior that depends on it (cash bus 1 km = 4.000). Do not widen visibility so a test can reach in.

### Test doubles

- Real domain objects are the default. They are fast and deterministic.
- A dependency the service calls (repository, clock, payment gateway) gets an in-memory **fake** that implements its interface. Assert the state of the fake after the call, not the calls made on it.
- A **mock** is acceptable at the adapter seam where the framework rule already uses one: `@WebMvcTest` mocks the service, FastAPI `dependency_overrides` replaces a dependency. There, assert the HTTP mapping (status, body). Verify an interaction only when the spec's behavior is that interaction and no state can show it.
- Time is injected. A rule that depends on time (QR rotates every 30 seconds, ticket validity, free-fare window) receives a clock, and the test passes a fixed one. No `sleep`, no real "now".
- No randomness. If an id is generated, do not assert it unless the spec fixes it.

### When a test fails

1. Re-read the cited oracle. If the test copied it wrongly (typo, wrong section), fix the test and write that in the `TEST.md` Note cell.
2. If the test matches the oracle, the code is wrong. Fix production code inside the files of `PLAN.md`.
3. If the oracle is ambiguous or two sources disagree, stop and ask. Do not choose.
4. Never change an expected value to match the actual output. Never delete or skip a failing behavior test to get a green run.

## 5. Self-review before running

Read each test once against this list. Fix or remove a test that fails any line.

- [ ] Cites a T-id or U-id and an oracle for every expected literal.
- [ ] Calls only public surface; no private names, no reflection, no widened visibility.
- [ ] Asserts an outcome a caller can observe, not an internal call sequence.
- [ ] Contains no copy of the production formula.
- [ ] No snapshot, golden file, or pasted run output.
- [ ] One behavior; the name has no "and".
- [ ] No branching or looping in the body; tables use parameterization with row ids.
- [ ] Deterministic: fixed clock, no sleep, no network, no shared mutable state between tests, overrides reset.
- [ ] Money is integer VND, distance is integer metres. No float in an expected fare.
- [ ] The Catches cell names a bug this exact test would detect.
- [ ] Lives in the file `PLAN.md` names, in the framework's layout.

## 6. Framework patterns

Names below are illustrative. Use the names `PLAN.md` gives. Setup and commands come from the framework rule.

### pytest (domain, `api/tests/domain/`)

```python
import pytest

from domain.fare import metro_fare_between, MetroLine  # names from PLAN.md


def test_u1_metro_station_1_to_2_on_line_2a_costs_8595():
    # Given
    line = MetroLine.LINE_2A

    # When
    fare = metro_fare_between(line, from_station=1, to_station=2)

    # Then
    assert fare.vnd == 8_595  # P0 §5.1


@pytest.mark.parametrize(
    "to_station, expected_vnd",
    [
        pytest.param(2, 8_595, id="adjacent-station"),
        pytest.param(12, 18_625, id="end-of-line"),
    ],
)
def test_u2_metro_fare_matches_published_figures(to_station, expected_vnd):
    fare = metro_fare_between(MetroLine.LINE_2A, from_station=1, to_station=to_station)

    assert fare.vnd == expected_vnd  # P0 §5.1


def test_u3_second_active_card_is_refused_and_first_stays_active():
    # Given
    first_card = an_active_app_qr()
    account = an_account_with(first_card)

    # When / Then
    with pytest.raises(OneActiveCardViolation):  # P0 §1: one card at a time
        account.activate(a_new_nfc_card())

    assert account.active_card() == first_card
```

HTTP tests use `TestClient` from `app.main:app`, assert status and the integer field, and reset `app.dependency_overrides` in a fixture teardown so a failure still cleans up.

### JUnit 5 (calculator and service, `server/src/test/java/<base>/service/`)

```java
class HoldFareUntilEndOfRouteTest {

    @Test
    @DisplayName("U2 no tap-out: release is 0 and the hold stays")
    void noTapOut_releasesNothing() {
        // Given
        var ledger = new InMemoryLedger();
        var service = new RideServiceImpl(ledger, new FareCalculator(), fixedClock());
        service.hold(sixKmRideOnElectronicBus());

        // When
        service.closeWithoutTapOut(rideId());

        // Then
        assertThat(ledger.releasedFor(rideId())).isEqualTo(0L); // P0 §5.2
    }

    @ParameterizedTest(name = "{0}: cash bus {1} m costs {2} VND")
    @CsvSource({
        "one-km, 1000, 4000",
    })
    void cashBusFare_roundsUpToThousand(String partition, int metres, long expectedVnd) {
        assertThat(CashBusFare.forDistance(metres).vnd()).isEqualTo(expectedVnd); // P0 §2, §4
    }
}
```

Plain JUnit for domain; no Spring context. `@WebMvcTest` with the Boot-version mock annotation for controllers, asserting status and JSON field.

### Vitest + Testing Library (`web/`, colocated)

```tsx
import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { FareQuote } from "./FareQuote";

describe("FareQuote", () => {
  it("U5 shows the fare the API returned without recomputing it", () => {
    render(<FareQuote fareVnd={8_595} />); // P0 §5.1; display format from the screen spec

    expect(screen.getByRole("status").textContent).toContain("8.595");
  });
});
```

The UI test checks that the screen shows what the API returned. It never computes a fare. Query order follows Testing Library: role, label, text; `getByTestId` last. No snapshots. An `async` Server Component goes to Playwright. Add a matcher package such as `@testing-library/jest-dom` only if `PLAN.md` lists it.

## 7. Do not add

Property-based testing, snapshot or approval testing, a time-freezing library, a second mocking library, or a second test runner, unless that task's References row is approved. A fixed clock passed through a port covers time.

## References

Principles, not text to paste:

| Item | Source |
|---|---|
| Test via public APIs; state, not interactions; behaviors, not methods; no logic in tests; DAMP | https://abseil.io/resources/swe-book/html/ch12.html |
| Test behavior, not implementation | https://testing.googleblog.com/2013/08/testing-on-toilet-test-behavior-not.html |
| Behavioral and structure-insensitive tests | https://testdesiderata.com/ |
| Test the way the software is used | https://testing-library.com/docs/guiding-principles |
| Query priority | https://testing-library.com/docs/queries/about/ |
| pytest parametrize | https://docs.pytest.org/en/stable/how-to/parametrize.html |
| JUnit user guide | https://docs.junit.org/current/user-guide/ |
| Framework test setup | `unipass-fastapi`, `unipass-spring-boot`, `unipass-nextjs` |

Public agent-skill repositories for unit tests (for example the `java-junit` skill in `github/awesome-copilot`) were seen and not adopted. No third-party agent repository is copied.
