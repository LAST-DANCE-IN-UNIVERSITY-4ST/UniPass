package vn.unipass.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Keys of the physical card request module, read from .env without a default: the local directory the three uploaded photos
 * are written to, and the secret that keys the HMAC of the applicant's CCCD number (UNI-32 Q1).
 */
@ConfigurationProperties(prefix = "unipass.physical-card")
public record PhysicalCardProperties(String uploadDir, String idNumberPepper) {
}
