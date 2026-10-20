package vn.unipass.clearing.domain.model;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import vn.unipass.clearing.domain.error.InvalidProfile;

/**
 * The passenger profile row (tblPassenger) of an app account. Contacts come from the sign-up identifier and linked methods,
 * not from the profile form. Source: docs/database/03-passenger-identity-entitlement.md §4.1, SPECS Q-A41, Q-A49.
 */
public final class PassengerProfile {

    public static final int MAX_NAME_LENGTH = 150;
    public static final String DEFAULT_LANGUAGE = "vi";
    private static final Set<String> LANGUAGES = Set.of("vi", "en", "id");

    private final UUID passengerId;
    private final UUID userAccountId;
    private String fullName;
    private LocalDate dateOfBirth;
    private Gender gender;
    private String preferredLanguage;
    private String email;
    private String phoneE164;
    private VerificationLevel verificationLevel;

    /** Rebuilds a profile from stored values. Source: 03 §4.1. */
    public PassengerProfile(UUID passengerId, UUID userAccountId, String fullName, LocalDate dateOfBirth, Gender gender,
            String preferredLanguage, String email, String phoneE164, VerificationLevel verificationLevel) {
        this.passengerId = Objects.requireNonNull(passengerId, "passengerId");
        this.userAccountId = Objects.requireNonNull(userAccountId, "userAccountId");
        this.fullName = Objects.requireNonNull(fullName, "fullName");
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.preferredLanguage = Objects.requireNonNull(preferredLanguage, "preferredLanguage");
        this.email = email;
        this.phoneE164 = phoneE164;
        this.verificationLevel = Objects.requireNonNull(verificationLevel, "verificationLevel");
    }

    /** The editable part of the profile form, checked against the agreed rules. Source: Q-A41. */
    public record Details(String fullName, LocalDate dateOfBirth, Gender gender, String preferredLanguage) {
    }

    /**
     * Checks the form: full name required and at most 150 characters, date of birth required and not after today,
     * gender MALE/FEMALE/OTHER, language vi/en/id (default vi). Source: Q-A41, U26.
     */
    public static Details checkDetails(String fullName, LocalDate dateOfBirth, String gender, String preferredLanguage,
            LocalDate today) {
        String name = fullName == null ? "" : fullName.trim();
        if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
            throw new InvalidProfile("fullName");
        }
        if (dateOfBirth == null || dateOfBirth.isAfter(today)) {
            throw new InvalidProfile("dateOfBirth");
        }
        Gender parsedGender = null;
        if (gender != null && !gender.isBlank()) {
            try {
                parsedGender = Gender.valueOf(gender.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException unknown) {
                throw new InvalidProfile("gender");
            }
        }
        String language = preferredLanguage == null || preferredLanguage.isBlank()
                ? DEFAULT_LANGUAGE
                : preferredLanguage.trim().toLowerCase(Locale.ROOT);
        if (!LANGUAGES.contains(language)) {
            throw new InvalidProfile("preferredLanguage");
        }
        return new Details(name, dateOfBirth, parsedGender, language);
    }

    /** Opens the profile with the checked form, the account's contacts and the starting verification level. Source: Q-A36, Q-A37, Q-A49. */
    public static PassengerProfile create(UUID passengerId, UUID userAccountId, Details details, String email,
            String phoneE164, VerificationLevel level) {
        return new PassengerProfile(passengerId, userAccountId, details.fullName(), details.dateOfBirth(),
                details.gender(), details.preferredLanguage(), email, phoneE164, level);
    }

    /** Replaces the editable fields; contacts and verification level stay. Source: Q-A44, Q-A49. */
    public void update(Details details) {
        fullName = details.fullName();
        dateOfBirth = details.dateOfBirth();
        gender = details.gender();
        preferredLanguage = details.preferredLanguage();
    }

    /** Records a newly verified email. Source: Q-A47. */
    public void linkEmail(String verifiedEmail) {
        email = verifiedEmail;
    }

    /** Records a newly verified phone; a verified phone raises the level to PHONE_OTP. Source: Q-A47, Q-A37. */
    public void linkPhone(String verifiedPhoneE164) {
        phoneE164 = verifiedPhoneE164;
        if (verificationLevel == VerificationLevel.NONE) {
            verificationLevel = VerificationLevel.PHONE_OTP;
        }
    }

    /** Profile id. Source: 03 §4.1. */
    public UUID passengerId() {
        return passengerId;
    }

    /** Owning app account. Source: UP-PAX-02. */
    public UUID userAccountId() {
        return userAccountId;
    }

    /** Full name. Source: 03 §4.1. */
    public String fullName() {
        return fullName;
    }

    /** Date of birth. Source: 03 §4.1. */
    public Optional<LocalDate> dateOfBirth() {
        return Optional.ofNullable(dateOfBirth);
    }

    /** Gender, if given. Source: Q-A41. */
    public Optional<Gender> gender() {
        return Optional.ofNullable(gender);
    }

    /** Preferred language. Source: Q-A41. */
    public String preferredLanguage() {
        return preferredLanguage;
    }

    /** Verified email, if any. Source: Q-A49. */
    public Optional<String> email() {
        return Optional.ofNullable(email);
    }

    /** Verified phone in E.164, if any; stored encrypted. Source: Q-A35, Q-A49. */
    public Optional<String> phoneE164() {
        return Optional.ofNullable(phoneE164);
    }

    /** Verification level. Source: Q-A37. */
    public VerificationLevel verificationLevel() {
        return verificationLevel;
    }
}
