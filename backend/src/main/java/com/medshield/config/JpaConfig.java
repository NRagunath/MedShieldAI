package com.medshield.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@Configuration
@EnableJpaAuditing
public class JpaConfig {
    // Enables JPA auditing for @CreatedDate and @LastModifiedDate annotations
}
