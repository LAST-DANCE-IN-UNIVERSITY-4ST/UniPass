package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.dto.response.aimodel.TrainingProgressResponse;

/** UNI-91 TEST.md U67: the state of a training run as the admin screen reads it. Plain JUnit, no Spring. */
class TrainingProgressTrackerTest {

    private TrainingProgressTracker tracker;

    @BeforeEach
    void setUp() {
        tracker = new TrainingProgressTracker(Clock.fixed(Instant.parse("2026-12-03T05:00:00Z"), ZoneOffset.UTC));
    }

    private static String[] states(TrainingProgressResponse progress) {
        return progress.steps().stream().map(TrainingProgressResponse.Step::state).toArray(String[]::new);
    }

    @Test
    @DisplayName("U67: before any run the status is IDLE and every step waits")
    void idleBeforeAnyRun() {
        TrainingProgressResponse progress = tracker.snapshot();

        assertThat(progress.status()).isEqualTo("IDLE");
        assertThat(states(progress)).containsExactly("PENDING", "PENDING", "PENDING");
        assertThat(progress.trainPercent()).isNull();
    }

    @Test
    @DisplayName("U67: a run that goes through the three steps ends DONE with the saved version")
    void aRunThroughThreeSteps() {
        assertThat(tracker.begin(70, 30)).isTrue();
        tracker.step(TrainingProgressTracker.LOAD_DATA);
        assertThat(states(tracker.snapshot())).containsExactly("RUNNING", "PENDING", "PENDING");
        tracker.step(TrainingProgressTracker.TRAIN);
        assertThat(states(tracker.snapshot())).containsExactly("DONE", "RUNNING", "PENDING");
        tracker.step(TrainingProgressTracker.SAVE);
        tracker.done("v003-logit");

        TrainingProgressResponse progress = tracker.snapshot();
        assertThat(progress.status()).isEqualTo("DONE");
        assertThat(states(progress)).containsExactly("DONE", "DONE", "DONE");
        assertThat(progress.versionId()).isEqualTo("v003-logit");
        assertThat(progress.trainPercent()).isEqualTo(70);
        assertThat(progress.maxIterations()).isEqualTo(30);
    }

    @Test
    @DisplayName("U67: a failure at the second step marks it FAILED, leaves the third waiting and keeps the message")
    void aFailureAtTheSecondStep() {
        tracker.begin(80, 50);
        tracker.step(TrainingProgressTracker.LOAD_DATA);
        tracker.step(TrainingProgressTracker.TRAIN);
        tracker.fail("Dịch vụ AI không trả lời");

        TrainingProgressResponse progress = tracker.snapshot();
        assertThat(progress.status()).isEqualTo("FAILED");
        assertThat(states(progress)).containsExactly("DONE", "FAILED", "PENDING");
        assertThat(progress.message()).isEqualTo("Dịch vụ AI không trả lời");
    }

    @Test
    @DisplayName("U67: a second run cannot begin while one is running, but can after it ends")
    void oneRunAtATime() {
        assertThat(tracker.begin(80, 50)).isTrue();
        assertThat(tracker.begin(90, 10)).isFalse();
        assertThat(tracker.snapshot().trainPercent()).isEqualTo(80);

        tracker.fail("stop");

        assertThat(tracker.begin(90, 10)).isTrue();
        assertThat(states(tracker.snapshot())).containsExactly("PENDING", "PENDING", "PENDING");
    }
}
