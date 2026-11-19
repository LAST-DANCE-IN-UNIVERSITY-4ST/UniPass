package vn.unipass.config;

import java.time.Duration;
import org.springframework.boot.web.client.ClientHttpRequestFactories;
import org.springframework.boot.web.client.ClientHttpRequestFactorySettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class MailOutboundConfig {

  // Short timeouts so OTP registration does not hang for minutes when the provider is down.
  @Bean
  RestTemplate resendMailRestTemplate() {
    ClientHttpRequestFactorySettings settings = ClientHttpRequestFactorySettings.DEFAULTS
        .withConnectTimeout(Duration.ofSeconds(15))
        .withReadTimeout(Duration.ofSeconds(30));
    return new RestTemplate(ClientHttpRequestFactories.get(settings));
  }
}