package vn.unipass.dto.response.guard;

/** One quality gate of a promotion as the screen shows it: code, title, whether it holds, the value found and the value required. UNI-97 SPECS Q9. */
public record GateCheckResponse(String code, String title, boolean passed, String actual, String required) {
}
