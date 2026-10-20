package vn.unipass.clearing.adapter.web.dto.request;

/** JSON value of the sign-up or link method; any other value is a 400. Source: SPECS §4.9 (Q-A39), Q-A47. */
public enum RegistrationMethodDto {
    EMAIL,
    PHONE
}
