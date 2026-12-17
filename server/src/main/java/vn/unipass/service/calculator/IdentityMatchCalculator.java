package vn.unipass.service.calculator;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Compares what is printed on a proof (student card, household papers, certificate) with what the server read from the citizen ID:
 * the name and the date of birth must be the same, the place only has to point at the same province. Pure text rules.
 * Source: .vibe/UNI-90/SPECS.md Q27 and the human's request of 16/11/2026 to compare name, date of birth and place of origin.
 */
public final class IdentityMatchCalculator {

    private static final List<DateTimeFormatter> DATE_FORMATS = List.of(
            DateTimeFormatter.ofPattern("dd/MM/yyyy"), DateTimeFormatter.ofPattern("d/M/yyyy"),
            DateTimeFormatter.ofPattern("dd-MM-yyyy"), DateTimeFormatter.ISO_LOCAL_DATE);

    private IdentityMatchCalculator() {}

    /** Lower case, no accents, đ as d, single spaces. "Nguyễn  Văn A" and "NGUYEN VAN A" become the same text. */
    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String decomposed = Normalizer.normalize(text.strip().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").replace('đ', 'd');
        return decomposed.replaceAll("[^a-z0-9 ,]", " ").replaceAll("\\s+", " ").strip();
    }

    /** True when both names are present and equal after normalising. A missing name is not a match. */
    public static boolean sameName(String a, String b) {
        String left = normalize(a);
        return !left.isEmpty() && left.equals(normalize(b));
    }

    /** The date in dd/MM/yyyy, d/M/yyyy, dd-MM-yyyy or yyyy-MM-dd; empty when it cannot be read. */
    public static Optional<LocalDate> parseDate(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        for (DateTimeFormatter format : DATE_FORMATS) {
            try {
                return Optional.of(LocalDate.parse(text.strip(), format));
            } catch (DateTimeParseException ignored) {
                // try the next format
            }
        }
        return Optional.empty();
    }

    /**
     * True when the two places name the same province or city: the last part of each address, without "tỉnh", "thành phố", "TP"
     * or "Hà Nội"-style prefixes, is equal or one contains the other. Both must be present.
     */
    public static boolean samePlace(String a, String b) {
        String left = province(a);
        String right = province(b);
        return !left.isEmpty() && !right.isEmpty() && (left.equals(right) || left.contains(right) || right.contains(left));
    }

    private static String province(String place) {
        String normalized = normalize(place);
        if (normalized.isEmpty()) {
            return "";
        }
        String[] parts = normalized.split(",");
        String last = parts[parts.length - 1].strip();
        return last.replaceFirst("^(tinh|thanh pho|tp)\\s+", "").strip();
    }

    /**
     * Field-level mismatches between CCCD facts and what was read from a concession proof. Unreadable proof name is
     * {@code NAME_UNREADABLE}; missing birth or place on the proof is not a mismatch. Source: UNI-90 Q28.
     */
    public static List<String> proofAgainstCccdMismatches(
            String cccdFullName,
            LocalDate cccdDateOfBirth,
            String cccdPlaceOfOrigin,
            String proofFullName,
            String proofDateOfBirthText,
            String proofPlaceOrAddress) {
        List<String> mismatches = new ArrayList<>();
        if (proofFullName == null || proofFullName.isBlank()) {
            mismatches.add("NAME_UNREADABLE");
        } else if (!sameName(cccdFullName, proofFullName)) {
            mismatches.add("FULL_NAME");
        }
        Optional<LocalDate> proofBirth = parseDate(proofDateOfBirthText);
        if (proofBirth.isPresent() && cccdDateOfBirth != null && !proofBirth.get().equals(cccdDateOfBirth)) {
            mismatches.add("DATE_OF_BIRTH");
        }
        if (proofPlaceOrAddress != null
                && !proofPlaceOrAddress.isBlank()
                && cccdPlaceOfOrigin != null
                && !cccdPlaceOfOrigin.isBlank()
                && !samePlace(cccdPlaceOfOrigin, proofPlaceOrAddress)) {
            mismatches.add("PLACE_OF_ORIGIN");
        }
        return List.copyOf(mismatches);
    }
}
