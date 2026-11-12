package vn.unipass.config;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The Cloudinary client. It exists, and its settings are required, only when STORAGE_PROVIDER=cloudinary; with Supabase the
 * CLOUDINARY_* variables are not read. Source: .vibe/UNI-86/PLAN.md §9 C2, C6; SPECS.md Q21.
 */
@Configuration
@ConditionalOnProperty(name = "STORAGE_PROVIDER", havingValue = "cloudinary")
@EnableConfigurationProperties(CloudinaryProperties.class)
public class CloudinaryConfig {

    // timeout is the SDK's wait, in seconds, for an answer from Cloudinary (UNI-86 Q9); secure keeps every URL on https.
    @Bean
    public Cloudinary cloudinary(CloudinaryProperties properties) {
        return new Cloudinary(ObjectUtils.asMap(
                "cloud_name", properties.cloudName(),
                "api_key", properties.apiKey(),
                "api_secret", properties.apiSecret(),
                "secure", true,
                "timeout", properties.timeoutSeconds()));
    }
}
