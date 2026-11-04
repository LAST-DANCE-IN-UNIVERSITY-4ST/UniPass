package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.Authenticator;
import java.net.CookieHandler;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import vn.unipass.config.SupabaseProperties;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

@DisplayName("SupabaseEvidenceStorage Unit Tests")
class SupabaseEvidenceStorageTest {

    private FakeHttpClient httpClient;
    private SupabaseEvidenceStorage storage;

    private static final String SUPABASE_URL = "https://xyzcompany.supabase.co";
    private static final String SUPABASE_KEY = "test-service-role-key";
    private static final String BUCKET = "evidence";

    @BeforeEach
    void setUp() {
        httpClient = new FakeHttpClient();
        SupabaseProperties properties = new SupabaseProperties(SUPABASE_URL, SUPABASE_KEY, BUCKET);
        storage = new SupabaseEvidenceStorage(properties, httpClient);
    }

    @Test
    @DisplayName("store uploads binary to Supabase Storage REST endpoint with required headers")
    void storeUploadsToSupabase() throws Exception {
        httpClient.nextStatusCode = 200;
        httpClient.nextBody = "{\"Id\":\"123\",\"Key\":\"evidence/test.pdf\"}";

        byte[] content = "test pdf content".getBytes(StandardCharsets.UTF_8);
        String key = "statements/stmt-1/test.pdf";

        String resultKey = storage.store(key, new ByteArrayInputStream(content), content.length, "application/pdf");

        assertThat(resultKey).isEqualTo(key);

        HttpRequest sent = httpClient.lastRequest;
        assertThat(sent).isNotNull();
        assertThat(sent.uri().toString()).isEqualTo("https://xyzcompany.supabase.co/storage/v1/object/evidence/statements/stmt-1/test.pdf");
        assertThat(sent.headers().firstValue("apikey")).contains("test-service-role-key");
        assertThat(sent.headers().firstValue("Authorization")).contains("Bearer test-service-role-key");
        assertThat(sent.headers().firstValue("Content-Type")).contains("application/pdf");
        assertThat(sent.headers().firstValue("x-upsert")).contains("true");
        assertThat(sent.method()).isEqualTo("POST");
    }

    @Test
    @DisplayName("store throws UNCATEGORIZED_EXCEPTION when Supabase returns non-2xx")
    void storeThrowsOnSupabaseError() {
        httpClient.nextStatusCode = 500;
        httpClient.nextBody = "Internal Server Error";

        byte[] content = "pdf".getBytes(StandardCharsets.UTF_8);
        assertThatThrownBy(() -> storage.store("k.pdf", new ByteArrayInputStream(content), content.length, "application/pdf"))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.UNCATEGORIZED_EXCEPTION);
    }

    @Test
    @DisplayName("store throws UNCATEGORIZED_EXCEPTION on IOException")
    void storeThrowsOnIOException() {
        httpClient.nextIOException = new IOException("Connection reset");

        byte[] content = "pdf".getBytes(StandardCharsets.UTF_8);
        assertThatThrownBy(() -> storage.store("k.pdf", new ByteArrayInputStream(content), content.length, "application/pdf"))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.UNCATEGORIZED_EXCEPTION);
    }

    @Test
    @DisplayName("loadAsResource downloads from Supabase authenticated endpoint and returns resource")
    void loadAsResourceSuccess() throws Exception {
        byte[] expectedBytes = "downloaded file bytes".getBytes(StandardCharsets.UTF_8);
        httpClient.nextStatusCode = 200;
        httpClient.nextBody = expectedBytes;

        Resource resource = storage.loadAsResource("statements/s1/proof.png");

        assertThat(resource).isNotNull();
        assertThat(resource.getContentAsByteArray()).isEqualTo(expectedBytes);
        assertThat(resource.getFilename()).isEqualTo("proof.png");

        HttpRequest sent = httpClient.lastRequest;
        assertThat(sent).isNotNull();
        assertThat(sent.uri().toString()).isEqualTo("https://xyzcompany.supabase.co/storage/v1/object/authenticated/evidence/statements/s1/proof.png");
        assertThat(sent.headers().firstValue("apikey")).contains("test-service-role-key");
        assertThat(sent.method()).isEqualTo("GET");
    }

    @Test
    @DisplayName("loadAsResource throws EVIDENCE_NOT_FOUND when Supabase returns 404")
    void loadAsResourceNotFound() {
        httpClient.nextStatusCode = 404;

        assertThatThrownBy(() -> storage.loadAsResource("statements/missing.pdf"))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("errorCode", ErrorCode.EVIDENCE_NOT_FOUND);
    }

    @Test
    @DisplayName("delete calls Supabase DELETE endpoint")
    void deleteCallsSupabase() {
        httpClient.nextStatusCode = 200;
        httpClient.nextBody = "ok";

        storage.delete("statements/delete.pdf");

        HttpRequest sent = httpClient.lastRequest;
        assertThat(sent).isNotNull();
        assertThat(sent.uri().toString()).isEqualTo("https://xyzcompany.supabase.co/storage/v1/object/evidence/statements/delete.pdf");
        assertThat(sent.method()).isEqualTo("DELETE");
    }

    @Test
    @DisplayName("exists returns true on 200 and false on 404")
    void existsChecksEndpoint() {
        httpClient.nextStatusCode = 200;
        assertThat(storage.exists("file.pdf")).isTrue();

        httpClient.nextStatusCode = 404;
        assertThat(storage.exists("missing.pdf")).isFalse();
    }

    static class FakeHttpClient extends HttpClient {
        HttpRequest lastRequest;
        int nextStatusCode = 200;
        Object nextBody = "";
        IOException nextIOException;

        @Override
        public Optional<CookieHandler> cookieHandler() {
            return Optional.empty();
        }

        @Override
        public Optional<Duration> connectTimeout() {
            return Optional.empty();
        }

        @Override
        public Redirect followRedirects() {
            return Redirect.NEVER;
        }

        @Override
        public Optional<ProxySelector> proxy() {
            return Optional.empty();
        }

        @Override
        public SSLContext sslContext() {
            return null;
        }

        @Override
        public SSLParameters sslParameters() {
            return null;
        }

        @Override
        public Optional<Authenticator> authenticator() {
            return Optional.empty();
        }

        @Override
        public Version version() {
            return Version.HTTP_2;
        }

        @Override
        public Optional<Executor> executor() {
            return Optional.empty();
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> responseInfo) throws IOException {
            this.lastRequest = request;
            if (nextIOException != null) {
                throw nextIOException;
            }
            return new HttpResponse<>() {
                @Override
                public int statusCode() {
                    return nextStatusCode;
                }

                @Override
                public HttpRequest request() {
                    return request;
                }

                @Override
                public Optional<HttpResponse<T>> previousResponse() {
                    return Optional.empty();
                }

                @Override
                public HttpHeaders headers() {
                    return HttpHeaders.of(Map.of(), (k, v) -> true);
                }

                @Override
                public T body() {
                    return (T) nextBody;
                }

                @Override
                public Optional<SSLSession> sslSession() {
                    return Optional.empty();
                }

                @Override
                public URI uri() {
                    return request.uri();
                }

                @Override
                public Version version() {
                    return Version.HTTP_2;
                }
            };
        }

        @Override
        public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request, HttpResponse.BodyHandler<T> responseInfo) {
            throw new UnsupportedOperationException();
        }

        @Override
        public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request, HttpResponse.BodyHandler<T> responseInfo, HttpResponse.PushPromiseHandler<T> pushPromiseHandler) {
            throw new UnsupportedOperationException();
        }
    }
}
