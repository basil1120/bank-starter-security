package com.kcbbank.platform.security.config;

import org.springframework.boot.actuate.endpoint.SanitizingFunction;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

@Configuration
public class ActuatorConfig {

    @Bean
    public SanitizingFunction sanitizingFunction() {
        List<String> keysToSanitize = Arrays.asList(
                "password", "secret", "key", "token",
                ".*credentials.*", "vcap_services",
                "jasypt.*", ".*password.*", ".*secret.*",
                ".*key.*", ".*token.*", ".*username.*"
        );

        List<Pattern> patterns = keysToSanitize.stream()
                .map(Pattern::compile)
                .toList();

        return (data) -> {
            String key = data.getKey();
            for (Pattern pattern : patterns) {
                if (pattern.matcher(key.toLowerCase()).matches()) {
                    return data.withValue("******");
                }
            }
            return data;
        };
    }
}