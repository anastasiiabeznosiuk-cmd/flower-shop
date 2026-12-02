package com.ua.flower.shop;

import org.junit.jupiter.api.Test;

/**
 * Перевірка, що застосунок узагалі стартує (контекст Spring піднімається
 * на справжньому PostgreSQL з Testcontainers, Liquibase і validate проходять).
 */
class FlowerShopApplicationTests extends AbstractIntegrationTest {

    @Test
    void contextLoads() {
    }
}
