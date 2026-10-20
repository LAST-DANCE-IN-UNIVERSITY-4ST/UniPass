package vn.unipass.clearing.domain.model;

/** How a passenger signs up or links a contact: by email or by phone; the OTP goes through the same channel. Source: SPECS §4.9 (Q-A39, Q-A43), Q-A47. */
public enum RegistrationMethod {
    EMAIL(FactorType.EMAIL_OTP),
    PHONE(FactorType.SMS_OTP);

    private final FactorType factorType;

    RegistrationMethod(FactorType factorType) {
        this.factorType = factorType;
    }

    /** The factor kind that receives the OTP for this method. Source: Q-A43. */
    public FactorType factorType() {
        return factorType;
    }

    /** Normalizes the address for this method: lower-case email or E.164 phone. Source: Q-A39, P12. */
    public String normalize(String raw) {
        return this == EMAIL ? EmailAddress.parse(raw).value() : PhoneNumber.parse(raw).e164();
    }

    /** The method an identifier belongs to: a value in E.164 form is a phone, anything else an email. Source: Q-A39. */
    public static RegistrationMethod of(String normalizedIdentifier) {
        return normalizedIdentifier.startsWith("+") ? PHONE : EMAIL;
    }
}
