package com.myexpenses.monolith.infrastructure.persistence.config;

import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.context.annotation.Configuration;

/**
 * Registra el paquete de persistencia para el escaneo de entidades y repositorios JPA.
 */
@Configuration
@AutoConfigurationPackage(basePackages = "com.myexpenses.monolith.infrastructure.persistence")
public class PersistenceConfig {
}
