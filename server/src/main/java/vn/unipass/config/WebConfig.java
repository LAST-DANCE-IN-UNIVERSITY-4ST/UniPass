package vn.unipass.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.HandlerTypePredicate;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private static final String CONTROLLER_PACKAGE = "vn.unipass.controller";

    private final String apiBasePath;

    public WebConfig(@Value("${api.base-path}") String apiBasePath) {
        if (!apiBasePath.startsWith("/") || apiBasePath.endsWith("/")) {
            throw new IllegalStateException("API_BASE_PATH must start with '/' and must not end with '/', for example /api/v1");
        }
        this.apiBasePath = apiBasePath;
    }

    /** Adds API_BASE_PATH in front of every controller path, so a controller maps only its resource (for example /fares). */
    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurer.addPathPrefix(apiBasePath, HandlerTypePredicate.forBasePackage(CONTROLLER_PACKAGE));
    }
}
