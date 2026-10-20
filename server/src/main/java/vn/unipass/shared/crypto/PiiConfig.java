package vn.unipass.shared.crypto;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registers the personal-data keys and the phone crypto for every module. Source: .vibe/UNI-13/SPECS.md Q-A35. */
@Configuration
@EnableConfigurationProperties(PiiProperties.class)
public class PiiConfig {

    /** One PhoneCrypto built from PII_ENCRYPTION_KEY and PII_HASH_KEY. Source: Q-A35. */
    @Bean
    public PhoneCrypto phoneCrypto(PiiProperties properties) {
        return new PhoneCrypto(properties);
    }
}
