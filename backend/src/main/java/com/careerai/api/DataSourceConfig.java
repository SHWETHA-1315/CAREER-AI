package com.careerai.api;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import javax.sql.DataSource;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

@Configuration
public class DataSourceConfig {
    @Bean
    @Primary
    DataSource careerAiDataSource(
            @Value("${DATABASE_URL:}") String databaseUrl,
            @Value("${SPRING_DATASOURCE_URL:}") String springUrl,
            @Value("${SPRING_DATASOURCE_USERNAME:}") String springUsername,
            @Value("${SPRING_DATASOURCE_PASSWORD:}") String springPassword,
            @Value("${SPRING_DATASOURCE_DRIVER:}") String configuredDriver) {
        String url = !springUrl.isBlank() ? springUrl : databaseUrl;
        if (url.isBlank()) url = "jdbc:h2:mem:careerai;DB_CLOSE_DELAY=-1";
        DataSourceBuilder<?> builder = DataSourceBuilder.create();
        if (url.startsWith("postgres://") || url.startsWith("postgresql://")) {
            URI uri = URI.create(url);
            String user = springUsername;
            String password = springPassword;
            if (uri.getRawUserInfo() != null) {
                String[] credentials = uri.getRawUserInfo().split(":", 2);
                user = URLDecoder.decode(credentials[0], StandardCharsets.UTF_8);
                if (credentials.length > 1) password = URLDecoder.decode(credentials[1], StandardCharsets.UTF_8);
            }
            int port = uri.getPort() < 0 ? 5432 : uri.getPort();
            String path = uri.getRawPath() == null ? "" : uri.getRawPath();
            String query = uri.getRawQuery();
            String jdbcUrl = "jdbc:postgresql://" + uri.getHost() + ":" + port + path;
            if (query == null || query.isBlank()) jdbcUrl += "?sslmode=require";
            else if (!query.contains("sslmode=")) jdbcUrl += "?" + query + "&sslmode=require";
            else jdbcUrl += "?" + query;
            builder.url(jdbcUrl).username(user).password(password).driverClassName("org.postgresql.Driver");
        } else {
            builder.url(url);
            if (!springUsername.isBlank()) builder.username(springUsername);
            if (!springPassword.isBlank()) builder.password(springPassword);
            if (!configuredDriver.isBlank()) builder.driverClassName(configuredDriver);
            else if (url.startsWith("jdbc:postgresql:")) builder.driverClassName("org.postgresql.Driver");
            else if (url.startsWith("jdbc:h2:")) builder.driverClassName("org.h2.Driver");
        }
        return builder.build();
    }
}
