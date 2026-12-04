package vn.unipass.service.impl;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;
import vn.unipass.dto.response.aimodel.TrainingProgressResponse;

/**
 * Remembers which step the training run is on so the admin screen can show it while the run is going on. One run at a time; the state
 * lives in this process only, and the result of a finished run is the saved version (SPECS 1.60, Q72).
 */
@Component
public class TrainingProgressTracker {

    public static final String LOAD_DATA = "LOAD_DATA";
    public static final String TRAIN = "TRAIN";
    public static final String SAVE = "SAVE";
    private static final List<String> STEPS = List.of(LOAD_DATA, TRAIN, SAVE);

    private final Clock clock;
    private String status = "IDLE";
    private String versionId;
    private String message;
    private int trainPercent;
    private int maxIterations;
    private OffsetDateTime startedAt;
    private OffsetDateTime finishedAt;
    /** One entry per started step: index in STEPS, start millis, end millis (-1 while it runs). */
    private final List<long[]> stepTimes = new ArrayList<>();

    public TrainingProgressTracker(Clock clock) {
        this.clock = clock;
    }

    /** Starts a run; false when another one is running. */
    public synchronized boolean begin(int trainPercent, int maxIterations) {
        if ("RUNNING".equals(status)) {
            return false;
        }
        status = "RUNNING";
        versionId = null;
        message = null;
        this.trainPercent = trainPercent;
        this.maxIterations = maxIterations;
        startedAt = OffsetDateTime.now(clock);
        finishedAt = null;
        stepTimes.clear();
        return true;
    }

    /** Moves to a step; the one before it is finished. */
    public synchronized void step(String key) {
        closeRunning();
        stepTimes.add(new long[] {STEPS.indexOf(key), clock.millis(), -1});
    }

    /** The run ended well and saved this version. */
    public synchronized void done(String savedVersionId) {
        closeRunning();
        status = "DONE";
        versionId = savedVersionId;
        finishedAt = OffsetDateTime.now(clock);
    }

    /** The run stopped with this plain message; the step that was running is marked failed. */
    public synchronized void fail(String reason) {
        closeRunning();
        status = "FAILED";
        message = reason;
        finishedAt = OffsetDateTime.now(clock);
    }

    /** What the screen shows now. */
    public synchronized TrainingProgressResponse snapshot() {
        boolean failed = "FAILED".equals(status);
        long lastStarted = stepTimes.isEmpty() ? -1 : (long) stepTimes.get(stepTimes.size() - 1)[0];
        List<TrainingProgressResponse.Step> steps = new ArrayList<>();
        for (int i = 0; i < STEPS.size(); i++) {
            long[] times = stepTime(i);
            if (times == null) {
                steps.add(new TrainingProgressResponse.Step(STEPS.get(i), "PENDING", null));
            } else if (times[2] < 0) {
                steps.add(new TrainingProgressResponse.Step(STEPS.get(i), "RUNNING", clock.millis() - times[1]));
            } else {
                String state = failed && i == lastStarted ? "FAILED" : "DONE";
                steps.add(new TrainingProgressResponse.Step(STEPS.get(i), state, times[2] - times[1]));
            }
        }
        boolean idle = "IDLE".equals(status);
        return new TrainingProgressResponse(status, steps, versionId, message, idle ? null : trainPercent, idle ? null : maxIterations,
                startedAt, finishedAt);
    }

    private long[] stepTime(int index) {
        for (long[] times : stepTimes) {
            if (times[0] == index) {
                return times;
            }
        }
        return null;
    }

    private void closeRunning() {
        for (long[] times : stepTimes) {
            if (times[2] < 0) {
                times[2] = clock.millis();
            }
        }
    }
}
