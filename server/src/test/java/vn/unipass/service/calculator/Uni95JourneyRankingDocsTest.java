package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * UNI-95 parts E, F, H of docs/specs/architecture/06 (and 05 section 3A.9). Part one checks the arithmetic of the docs with a
 * reference calculator that lives only in this test: UNI-91 has no softmax (.vibe/UNI-95/SPECS.md Q7 C). Part two runs the same
 * three journeys of E3 through the real JourneyScoreCalculator with the weights of UNI-91 (Q13) and compares the best journey of
 * each rider type with the docs (B, B, A, A).
 */
class Uni95JourneyRankingDocsTest {

    /** Minutes in vehicle, waiting, walking, transfers and the fare in thousands of VND. */
    private record F(String id, double inVehicle, double waiting, double walk, double transfers, double costK) {
    }

    private static final double[] BASE = {0.05, 0.08, 0.09, 0.5, 0.1};

    private static double utility(F f, double[] b) {
        return -(b[0] * f.inVehicle() + b[1] * f.waiting() + b[2] * f.walk() + b[3] * f.transfers() + b[4] * f.costK());
    }

    private static double[] softmax(List<F> items, double[] b) {
        double[] e = new double[items.size()];
        double sum = 0;
        double max = items.stream().mapToDouble(f -> utility(f, b)).max().orElseThrow();
        for (int i = 0; i < e.length; i++) {
            e[i] = Math.exp(utility(items.get(i), b) - max);
            sum += e[i];
        }
        for (int i = 0; i < e.length; i++) {
            e[i] /= sum;
        }
        return e;
    }

    private static final F A = new F("A", 22, 5, 6, 1, 19.15);
    private static final F B = new F("B", 45, 3, 2, 0, 7.05);
    private static final F C = new F("C", 34, 6, 4, 1, 12.60);

    @Test
    @DisplayName("E1 06: three factors only, J1 (22 min, 1 transfer, 19.15) against J2 (45 min, 0, 7.05): U -3.515 and -2.955, P(J2) 0.64")
    void e1() {
        double[] beta = {0.05, 0, 0, 0.5, 0.1};
        F j1 = new F("J1", 22, 0, 0, 1, 19.15);
        F j2 = new F("J2", 45, 0, 0, 0, 7.05);
        assertThat(utility(j1, beta)).isCloseTo(-3.515, within(0.0005));
        assertThat(utility(j2, beta)).isCloseTo(-2.955, within(0.0005));
        assertThat(softmax(List.of(j1, j2), beta)[1]).isCloseTo(0.64, within(0.005));
    }

    @Test
    @DisplayName("E2 06: the same with a period ticket (fare 0): U -1.60 and -2.25, P(J1) 0.657")
    void e2() {
        double[] beta = {0.05, 0, 0, 0.5, 0};
        F j1 = new F("J1", 22, 0, 0, 1, 19.15);
        F j2 = new F("J2", 45, 0, 0, 0, 7.05);
        assertThat(utility(j1, beta)).isCloseTo(-1.60, within(0.0005));
        assertThat(utility(j2, beta)).isCloseTo(-2.25, within(0.0005));
        assertThat(softmax(List.of(j1, j2), beta)[0]).isCloseTo(0.657, within(0.001));
    }

    @ParameterizedTest(name = "E3 06 {0}")
    @CsvSource({
            "balanced,   0.05, 0.08, 0.09, 0.5, 0.10, 0.196, 0.576, 0.228",
            "low wallet, 0.05, 0.08, 0.09, 0.5, 0.20, 0.076, 0.752, 0.171",
            "in a hurry, 0.15, 0.24, 0.27, 0.5, 0.10, 0.442, 0.369, 0.190",
            "pass,       0.05, 0.08, 0.09, 0.5, 0.00, 0.402, 0.353, 0.244"})
    void e3(String rider, double time, double waiting, double walk, double transfer, double cost, double pa, double pb, double pc) {
        double[] p = softmax(List.of(A, B, C), new double[] {time, waiting, walk, transfer, cost});
        assertThat(p[0]).isCloseTo(pa, within(0.001));
        assertThat(p[1]).isCloseTo(pb, within(0.001));
        assertThat(p[2]).isCloseTo(pc, within(0.001));
    }

    @ParameterizedTest(name = "E4 06 {0}")
    @CsvSource({
            "cost x0.7,        0.05, 0.08, 0.09, 0.5,  0.07",
            "cost x1.3,        0.05, 0.08, 0.09, 0.5,  0.13",
            "time x0.7,        0.035, 0.056, 0.063, 0.5, 0.1",
            "time x1.3,        0.065, 0.104, 0.117, 0.5, 0.1",
            "transfer x0.7,    0.05, 0.08, 0.09, 0.35, 0.1",
            "transfer x1.3,    0.05, 0.08, 0.09, 0.65, 0.1"})
    void e4(String change, double time, double waiting, double walk, double transfer, double cost) {
        double[] p = softmax(List.of(A, B, C), new double[] {time, waiting, walk, transfer, cost});
        assertThat(p[1]).isGreaterThan(p[0]).isGreaterThan(p[2]);
    }

    @Test
    @DisplayName("E5 06: Lan, J1 (20, 3, 5, 1, 19.15) and J2 (45, 1, 5, 0, 7.05): U -4.105 and -3.485, P(J2) 0.65; with a ticket U -2.190 and -2.780, P(J1) 0.643")
    void e5() {
        F j1 = new F("J1", 20, 3, 5, 1, 19.15);
        F j2 = new F("J2", 45, 1, 5, 0, 7.05);
        assertThat(utility(j1, BASE)).isCloseTo(-4.105, within(0.0005));
        assertThat(utility(j2, BASE)).isCloseTo(-3.485, within(0.0005));
        assertThat(softmax(List.of(j1, j2), BASE)[1]).isCloseTo(0.65, within(0.005));
        double[] ticket = {0.05, 0.08, 0.09, 0.5, 0};
        assertThat(utility(j1, ticket)).isCloseTo(-2.190, within(0.0005));
        assertThat(utility(j2, ticket)).isCloseTo(-2.780, within(0.0005));
        assertThat(softmax(List.of(j1, j2), ticket)[0]).isCloseTo(0.643, within(0.001));
    }

    @Test
    @DisplayName("F1 06: B against A, the two factors that favour B most are the fare (+1.21) and the transfer (+0.50); the numbers are 12,100 VND, 1 transfer, 23 minutes")
    void f1() {
        double fare = (A.costK() - B.costK()) * BASE[4];
        double transfer = (A.transfers() - B.transfers()) * BASE[3];
        double time = (A.inVehicle() - B.inVehicle()) * BASE[0];
        double waitDiff = (A.waiting() - B.waiting()) * BASE[1];
        double walk = (A.walk() - B.walk()) * BASE[2];
        assertThat(fare).isCloseTo(1.21, within(0.005));
        assertThat(transfer).isCloseTo(0.50, within(0.005));
        assertThat(List.of(fare, transfer, time, waitDiff, walk).stream().sorted(Comparator.reverseOrder()).limit(2).toList())
                .containsExactly(fare, transfer);
        assertThat(Math.round((A.costK() - B.costK()) * 1000)).isEqualTo(12100);
        assertThat(Math.round(B.inVehicle() - A.inVehicle())).isEqualTo(23);
    }

    @Test
    @DisplayName("H1 06: ranks 1, 2, 1, 3, 5 give Top-1 0.40, MRR 0.607, NDCG@3 0.626")
    void h1() {
        int[] ranks = {1, 2, 1, 3, 5};
        double top1 = 0;
        double mrr = 0;
        double ndcg = 0;
        for (int rank : ranks) {
            top1 += rank == 1 ? 1 : 0;
            mrr += 1.0 / rank;
            ndcg += rank <= 3 ? 1.0 / (Math.log(rank + 1) / Math.log(2)) : 0;
        }
        assertThat(top1 / ranks.length).isCloseTo(0.40, within(0.0005));
        assertThat(mrr / ranks.length).isCloseTo(0.607, within(0.0005));
        assertThat(ndcg / ranks.length).isCloseTo(0.626, within(0.0005));
    }

    // ---- Part two: the real score of UNI-91 with the weights of .vibe/UNI-91/SPECS.md Q13 ------------------------------

    private static final JourneyScoreCalculator.Weights W =
            new JourneyScoreCalculator.Weights(1_000_000, 2_000_000, 2_000_000, 15_000_000, 3_891, 150);

    private record Feature(String id, int inVehicle, int waiting, int walk, int transfers, long fareVnd) {
    }

    private static final List<Feature> THREE = List.of(new Feature("A", 22, 5, 6, 1, 19_150),
            new Feature("B", 45, 3, 2, 0, 7_050), new Feature("C", 34, 6, 4, 1, 12_600));

    @ParameterizedTest(name = "E3M 06 vs UNI-91 weights: {0} rider ranks {1} first")
    @CsvSource({"balanced, B", "low wallet, B", "in a hurry, A", "pass, A"})
    void e3WithTheRealScore(String rider, String docsBest) {
        int priorityPct = "in a hurry".equals(rider) ? 50 : 100;
        boolean lowWallet = "low wallet".equals(rider);
        boolean pass = "pass".equals(rider);
        String best = THREE.stream()
                .min(Comparator.comparingLong(f -> JourneyScoreCalculator.disutility(f.inVehicle(), f.waiting(), f.walk(),
                        f.transfers(), pass ? 0 : f.fareVnd(), priorityPct, lowWallet, W)))
                .orElseThrow().id();
        THREE.forEach(f -> System.out.println("UNI95-E3M " + rider + " " + f.id() + " = "
                + JourneyScoreCalculator.disutility(f.inVehicle(), f.waiting(), f.walk(), f.transfers(), pass ? 0 : f.fareVnd(),
                        priorityPct, lowWallet, W) / 1_000_000.0 + " minute-equivalents"));
        assertThat(best).isEqualTo(docsBest);
    }
}
