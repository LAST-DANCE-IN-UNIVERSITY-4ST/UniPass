package vn.unipass.domain.guard;

import java.util.Optional;

/**
 * Fixed names of the AI Guard models in tblAiModelRegistry. One model code per transport mode (Q70); the old single code {@link #CODE} is
 * retired when both mode models are ACTIVE (Q63). Source: .vibe/UNI-97/PLAN.md D6, §13; SPECS Q63, Q70; docs/database/10-ai.md §4.1.
 */
public final class GuardModel {

    /** The single model code before the split by mode; kept only so the old ACTIVE row can be retired (Q63). */
    public static final String CODE = "FRAUD_GUARD";
    public static final String BUS_CODE = "FRAUD_GUARD_BUS";
    public static final String METRO_CODE = "FRAUD_GUARD_METRO";
    public static final String PURPOSE = "FRAUD";
    public static final String SHADOW = "SHADOW";
    public static final String ACTIVE = "ACTIVE";
    public static final String RETIRED = "RETIRED";
    public static final String ISOLATION_FOREST = "ISOLATION_FOREST";
    public static final String RANDOM_FOREST = "RANDOM_FOREST";
    public static final String PERCENTILE = "PERCENTILE";
    public static final String PROBABILITY = "PROBABILITY";
    /** Registry rows of the two rules that raise alerts without a model (Q69). */
    public static final String CROSS_MODE_RULE_CODE = "IMPOSSIBLE_TRAVEL_RULE";
    public static final String CARD_VELOCITY_RULE_CODE = "CARD_VELOCITY_RULE";

    private GuardModel() {
    }

    /** The registry model code of a mode: FRAUD_GUARD_BUS or FRAUD_GUARD_METRO. */
    public static String codeOf(GuardMode mode) {
        return mode == GuardMode.METRO ? METRO_CODE : BUS_CODE;
    }

    /** The mode behind a registry model code; empty for any code that is not a per-mode Guard model. */
    public static Optional<GuardMode> modeOfCode(String modelCode) {
        if (BUS_CODE.equals(modelCode)) {
            return Optional.of(GuardMode.BUS);
        }
        if (METRO_CODE.equals(modelCode)) {
            return Optional.of(GuardMode.METRO);
        }
        return Optional.empty();
    }
}
