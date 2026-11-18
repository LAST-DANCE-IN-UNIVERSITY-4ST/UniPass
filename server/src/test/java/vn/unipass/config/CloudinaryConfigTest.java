package vn.unipass.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.cloudinary.Cloudinary;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/**
 * The Cloudinary client exists only when STORAGE_PROVIDER=cloudinary. Source: .vibe/UNI-86/TEST.md U16; SPECS Q21.
 */
class CloudinaryConfigTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner().withUserConfiguration(CloudinaryConfig.class);

    @Test
    @DisplayName("U16 with STORAGE_PROVIDER=cloudinary and valid settings the Cloudinary client exists")
    void u16_clientExistsWhenCloudinaryIsChosen() {
        runner.withPropertyValues(
                        "STORAGE_PROVIDER=cloudinary",
                        "unipass.cloudinary.cloud-name=demo",
                        "unipass.cloudinary.api-key=key",
                        "unipass.cloudinary.api-secret=secret",
                        "unipass.cloudinary.signed-url-ttl-seconds=300",
                        "unipass.cloudinary.timeout-seconds=30")
                .run(context -> assertThat(context).hasSingleBean(Cloudinary.class));
    }

    @Test
    @DisplayName("U16 with STORAGE_PROVIDER=supabase there is no Cloudinary client and no CLOUDINARY_* setting is asked for")
    void u16_noClientWhenSupabaseIsChosen() {
        runner.withPropertyValues("STORAGE_PROVIDER=supabase")
                .run(context -> assertThat(context).doesNotHaveBean(Cloudinary.class));
    }
}
