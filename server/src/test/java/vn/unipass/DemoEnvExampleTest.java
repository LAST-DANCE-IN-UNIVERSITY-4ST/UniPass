package vn.unipass;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Case T50 of .vibe/UNI-13/TEST.md: `cp .env.example .env` gives a value to every variable the API and compose read. */
class DemoEnvExampleTest {

    private static final Path REPO = Path.of("..");
    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([A-Z][A-Z0-9_]*)(?::-?[^}]*)?}");

    @Test
    @DisplayName("T50 every variable used by application.properties and docker-compose.yml has a demo value")
    void t50_everyUsedVariableHasValue() throws IOException {
        Set<String> used = placeholders(Path.of("src/main/resources/application.properties"));
        used.addAll(placeholders(REPO.resolve("docker-compose.yml")));
        Map<String, String> example = read(REPO.resolve(".env.example"));

        assertThat(used).allSatisfy(name -> assertThat(example.get(name)).as(name).isNotBlank()); // SPECS B39
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"JWT_SECRET", "OTP_HASH_SECRET"})
    @DisplayName("T50 demo keys decode to at least 32 bytes")
    void t50_demoKeysAreLongEnough(String name) throws IOException {
        String value = read(REPO.resolve(".env.example")).get(name);

        assertThat(Base64.getDecoder().decode(value)).hasSizeGreaterThanOrEqualTo(32); // P14
    }

    @Test
    @DisplayName("T52 compose runs Mailpit v1.31.4 on 1025/8025, the API mails it, .env.example uses port 1025")
    void t52_mailpitIsWiredForTheDemo() throws IOException {
        String compose = Files.readString(REPO.resolve("docker-compose.yml"));
        Map<String, String> example = read(REPO.resolve(".env.example"));

        assertThat(compose).contains("image: axllent/mailpit:v1.31.4") // Q-A28
                .contains("127.0.0.1:1025:1025")
                .contains("127.0.0.1:8025:8025")
                .contains("MAIL_HOST: mailpit");
        assertThat(example.get("MAIL_PORT")).isEqualTo("1025");
    }

    private static Set<String> placeholders(Path file) throws IOException {
        Set<String> names = new TreeSet<>();
        Matcher matcher = PLACEHOLDER.matcher(Files.readString(file));
        while (matcher.find()) {
            names.add(matcher.group(1));
        }
        return names;
    }

    private static Map<String, String> read(Path file) throws IOException {
        Map<String, String> values = new LinkedHashMap<>();
        for (String line : Files.readAllLines(file)) {
            String trimmed = line.strip();
            int eq = trimmed.indexOf('=');
            if (!trimmed.startsWith("#") && eq > 0) {
                values.put(trimmed.substring(0, eq), trimmed.substring(eq + 1));
            }
        }
        return values;
    }
}
