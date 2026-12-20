package vn.unipass.config;

import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.web.client.ClientHttpRequestFactories;
import org.springframework.boot.web.client.ClientHttpRequestFactorySettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.client.RestTemplate;

@Configuration
@EnableScheduling
@EnableConfigurationProperties({
        AuthProperties.class,
        FareMediumProperties.class,
        EvidenceProperties.class,
        ClearingProperties.class,
        SupabaseProperties.class,
        FileCacheProperties.class,
        PhysicalCardProperties.class,
        PassengerPiiProperties.class,
        AiRecommendationProperties.class,
        GeminiOcrProperties.class,
        RideProperties.class,
        TapProperties.class,
        ZaloPayProperties.class,
        PaymentProperties.class,
        NotificationProperties.class,
        MailProperties.class,
        JourneyProperties.class,
        AiGuardProperties.class
})
public class AppConfig {

    private final String aiServiceToken;

    public AppConfig(@Value("${AI_SERVICE_TOKEN:}") String aiServiceToken, @Value("${RENDER:false}") boolean render) {
        this.aiServiceToken = aiServiceToken.strip();
        if (render && this.aiServiceToken.isEmpty()) {
            throw new IllegalStateException("AI_SERVICE_TOKEN is required on Render");
        }
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }

    // One shared client: HTTP/2 lets the parallel calls to Supabase Storage share one connection (UNI-86 Q5).
    @Bean
    public HttpClient httpClient() {
        return HttpClient.newBuilder().version(HttpClient.Version.HTTP_2).connectTimeout(Duration.ofSeconds(10)).build();
    }

    // Threads that store the photos of one submission in parallel; each waits on the network, so virtual threads (UNI-86 Q5).
    @Bean(destroyMethod = "close")
    public ExecutorService storageExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }

    // Short, dedicated timeout so a stalled AI scorer never holds up the recommendation job (ADR-0003 "Sửa đổi 2026-11-02").
    @Bean
    public RestTemplate aiRecommendationRestTemplate(AiRecommendationProperties properties) {
        return aiClient(properties.timeoutMs(), properties.timeoutMs());
    }

    // Longer timeout for retraining the journey-ranking model, which takes seconds (UNI-91 SPECS 1.31).
    @Bean
    public RestTemplate aiTrainRestTemplate(AiRecommendationProperties properties) {
        return aiClient(properties.timeoutMs(), properties.trainTimeoutMs());
    }

    private RestTemplate aiClient(long connectMs, long readMs) {
        var settings = org.springframework.boot.http.client.ClientHttpRequestFactorySettings.defaults()
                .withConnectTimeout(Duration.ofMillis(connectMs))
                .withReadTimeout(Duration.ofMillis(readMs))
                .withRedirects(org.springframework.boot.http.client.ClientHttpRequestFactorySettings.Redirects.DONT_FOLLOW);
        RestTemplate client = new RestTemplate(ClientHttpRequestFactoryBuilder.detect().build(settings));
        if (!aiServiceToken.isEmpty()) {
            client.getInterceptors().add((request, body, execution) -> {
                request.getHeaders().setBearerAuth(aiServiceToken);
                return execution.execute(request, body);
            });
        }
        return client;
    }

    /** Timeout for Gemini CCCD OCR (upload base64 images + generateContent). */
    @Bean
    public RestTemplate geminiOcrRestTemplate(GeminiOcrProperties properties) {
        Duration timeout = Duration.ofMillis(properties.timeoutMs());
        ClientHttpRequestFactorySettings settings = ClientHttpRequestFactorySettings.DEFAULTS
                .withConnectTimeout(timeout)
                .withReadTimeout(timeout);
        return new RestTemplate(ClientHttpRequestFactories.get(settings));
    }

    // Dedicated timeouts so a slow ZaloPay call never holds a request thread for long (UNI-79).
    @Bean
    public RestTemplate zaloPayRestTemplate() {
        ClientHttpRequestFactorySettings settings = ClientHttpRequestFactorySettings.DEFAULTS
                .withConnectTimeout(Duration.ofSeconds(5))
                .withReadTimeout(Duration.ofSeconds(10));
        return new RestTemplate(ClientHttpRequestFactories.get(settings));
    }

    // One clock for OTP expiry, lock time and session age, so tests can fix the time (docs/agent/unit-test.md §4).
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
