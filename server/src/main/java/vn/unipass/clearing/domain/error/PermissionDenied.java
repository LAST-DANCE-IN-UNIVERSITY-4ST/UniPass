package vn.unipass.clearing.domain.error;

/** Signed-in user holds no effective role with the permission. Source: srs-01 UP-IAM-04. */
public final class PermissionDenied extends AuthError {

    /** Builds the rejection naming the missing permission code. Source: UP-IAM-04. */
    public PermissionDenied(String permissionCode) {
        super("Không có quyền " + permissionCode);
    }
}
