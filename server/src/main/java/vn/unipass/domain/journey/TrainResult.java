package vn.unipass.domain.journey;

import com.fasterxml.jackson.databind.JsonNode;

/** What the AI service returns after training: the card (sizes, held-out numbers) and the weights, both kept as JSON. Source: SPECS 1.54. */
public record TrainResult(JsonNode card, JsonNode model) {
}
