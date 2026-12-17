package vn.unipass.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.session.web.http.CookieSerializer;
import org.springframework.session.web.http.DefaultCookieSerializer;

/**
 * Session cookie and security-context storage for Spring Session JDBC.
 * Source: srs-01 UP-IAM-14, UP-IAM-23 (1), UP-IAM-24; docs/database/01-iam-rbac.md §4.4.
 */
@Configuration
public class SessionConfig {

    /** Session attribute holding STAFF or PASSENGER, read by the lifetime check. */
    public static final String USER_TYPE_ATTRIBUTE = "UNIPASS_USER_TYPE";

    /** Request attribute set at passenger login: the cookie Max-Age in seconds. */
    public static final String PERSISTENT_COOKIE_MAX_AGE_ATTRIBUTE = "vn.unipass.PERSISTENT_COOKIE_MAX_AGE";

    // The security context is kept in the server-side session, so logout and revocation act at once (UP-IAM-14, UP-IAM-25).
    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    // Cookie SESSION: HttpOnly, SameSite=Lax, Secure when the request is HTTPS (UP-IAM-14).
    // Staff cookie has no Max-Age, so closing the browser drops it (UP-IAM-23 (1)).
    // Passenger cookie gets Max-Age = passenger session lifetime, the "equivalent cookie setting" of UP-IAM-24.
    @Bean
    public CookieSerializer cookieSerializer() {
        DefaultCookieSerializer serializer = new PersistentCookieSerializer();
        serializer.setCookieName("SESSION");
        serializer.setUseHttpOnlyCookie(true);
        serializer.setSameSite("Lax");
        return serializer;
    }

    /**
     * DefaultCookieSerializer whose remember-me option sets Max-Age to Integer.MAX_VALUE; this one uses the
     * passenger lifetime the login put on the request instead.
     */
    private static final class PersistentCookieSerializer extends DefaultCookieSerializer {

        // Gives the passenger cookie the configured Max-Age when the session cookie is first written.
        @Override
        public void writeCookieValue(CookieValue cookieValue) {
            Object maxAge = cookieValue.getRequest().getAttribute(PERSISTENT_COOKIE_MAX_AGE_ATTRIBUTE);
            if (maxAge instanceof Integer seconds && cookieValue.getCookieMaxAge() < 0) {
                cookieValue.setCookieMaxAge(seconds);
            }
            super.writeCookieValue(cookieValue);
        }
    }
}
