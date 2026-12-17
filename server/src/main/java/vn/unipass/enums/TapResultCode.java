package vn.unipass.enums;

/** Gate decision on a tap. Source: docs/database/07-afc-events-rides.md §4.2 ResultCode. */
public enum TapResultCode {
    ALLOW,
    DENY_NO_MEDIA,
    DENY_BLACKLIST,
    DENY_INSUFFICIENT,
    DENY_WRONG_STATION,
    DENY_EXPIRED,
    DENY_ALREADY_USED
}
