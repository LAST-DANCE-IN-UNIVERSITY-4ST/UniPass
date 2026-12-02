package vn.unipass.domain.guard;

/** Fixed names of the AI Guard model in tblAiModelRegistry. Source: .vibe/UNI-97/PLAN.md D6; docs/database/10-ai.md §4.1. */
public final class GuardModel {

    public static final String CODE = "FRAUD_GUARD";
    public static final String PURPOSE = "FRAUD";
    public static final String SHADOW = "SHADOW";
    public static final String ACTIVE = "ACTIVE";
    public static final String RETIRED = "RETIRED";
    public static final String ISOLATION_FOREST = "ISOLATION_FOREST";
    public static final String RANDOM_FOREST = "RANDOM_FOREST";
    public static final String PERCENTILE = "PERCENTILE";
    public static final String PROBABILITY = "PROBABILITY";

    private GuardModel() {
    }
}
