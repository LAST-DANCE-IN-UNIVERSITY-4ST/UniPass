package vn.unipass.service.calculator;

import java.util.List;
import java.util.Locale;

/**
 * Maps {@code tblSystemLog.ServiceName} onto the log viewer's feature chips.
 * The first matching rule wins, so a name that contains two words keeps one feature.
 */
public final class SystemLogFeature {

    public static final List<String> CODES = List.of(
            "wallet", "ticket", "ride", "gate", "clearing", "docker", "system");

    private static final List<Rule> RULES = List.of(
            new Rule("docker", List.of("docker")),
            new Rule("wallet", List.of("wallet", "topup", "ledger", "pin")),
            new Rule("ticket", List.of("ticket", "faremedium", "physicalcard", "recommendation")),
            new Rule("ride", List.of("tap", "ride", "fare", "fraud")),
            new Rule("gate", List.of("network")),
            new Rule("clearing", List.of("settlement", "statement", "allocation", "clearing", "operator")));

    private SystemLogFeature() {}

    public static boolean known(String code) {
        return code != null && CODES.contains(code);
    }

    /** Feature chip for one stored service name. Blank and unknown names are {@code system}. */
    public static String codeOf(String serviceName) {
        if (serviceName == null || serviceName.isBlank()) {
            return "system";
        }
        String lower = serviceName.toLowerCase(Locale.ROOT);
        for (Rule rule : RULES) {
            for (String needle : rule.needles()) {
                if (lower.contains(needle)) {
                    return rule.code();
                }
            }
        }
        return "system";
    }

    public static List<Rule> rules() {
        return RULES;
    }

    public record Rule(String code, List<String> needles) {}
}
