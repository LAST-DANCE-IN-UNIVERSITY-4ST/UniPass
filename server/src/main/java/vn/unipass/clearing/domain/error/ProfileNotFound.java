package vn.unipass.clearing.domain.error;

/** The passenger has not saved a profile yet. Source: SPECS Q-A44. */
public final class ProfileNotFound extends AuthError {

    /** Builds the not-found answer. Source: Q-A44. */
    public ProfileNotFound() {
        super("Chưa có hồ sơ hành khách");
    }
}
