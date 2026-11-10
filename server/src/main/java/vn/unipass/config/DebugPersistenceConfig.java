package vn.unipass.config;

import javax.sql.DataSource;
import org.hibernate.cfg.AvailableSettings;
import org.springframework.boot.autoconfigure.orm.jpa.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.unipass.logging.DebugJdbcTemplate;
import vn.unipass.logging.EntityChangeLogger;

/** Turns on the request debug trace for both JPA entities and JDBC statements. */
@Configuration
public class DebugPersistenceConfig {

    @Bean
    public JdbcTemplate jdbcTemplate(DataSource dataSource) {
        return new DebugJdbcTemplate(dataSource);
    }

    @Bean
    public HibernatePropertiesCustomizer entityDebugInterceptor(EntityChangeLogger logger) {
        return properties -> properties.put(AvailableSettings.INTERCEPTOR, logger);
    }
}
