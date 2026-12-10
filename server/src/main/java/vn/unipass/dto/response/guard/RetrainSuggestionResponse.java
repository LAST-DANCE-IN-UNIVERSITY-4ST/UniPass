package vn.unipass.dto.response.guard;

/** Whether enough new staff labels exist to suggest a Retrain. It is only a suggestion, never an automatic start (SPECS Q9 M, Q14 a). */
public record RetrainSuggestionResponse(long newLabels, int minNewLabels, boolean suggested) {
}
