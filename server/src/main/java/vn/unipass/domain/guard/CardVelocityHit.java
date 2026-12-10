package vn.unipass.domain.guard;

import java.time.OffsetDateTime;

/** A run of refused taps without a route that broke the card rule (SPECS Q60, Q73): how many, in how many minutes, from when to when. */
public record CardVelocityHit(int refusedCount, int windowMinutes, OffsetDateTime firstAt, OffsetDateTime lastAt) {
}
