package com.ua.flower.shop;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Перевіряє міграції Liquibase на чистій БД: усі changeSet-и виконано,
 * таблиця, VIEW і функція існують. Записи у flowers тут не рахуємо:
 * інші тести очищують таблицю, а порядок запуску тестових класів не гарантований.
 */
class LiquibaseMigrationIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void allChangeSetsWereApplied() {
        List<String> ids = jdbcTemplate.queryForList(
                "SELECT id FROM databasechangelog ORDER BY orderexecuted", String.class);

        assertThat(ids).containsExactly(
                "001-create-flowers",
                "002-seed-flowers",
                "003-seed-more-flowers",
                "004-view-flower-category-stats",
                "004-function-flowers-total-price");
    }

    @Test
    void tableViewAndFunctionExist() {
        Integer tables = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_name = 'flowers'", Integer.class);
        Integer views = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.views WHERE table_name = 'flower_category_stats'",
                Integer.class);
        Integer functions = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM pg_proc WHERE proname = 'flowers_total_price'", Integer.class);

        assertThat(tables).isEqualTo(1);
        assertThat(views).isEqualTo(1);
        assertThat(functions).isEqualTo(1);
    }
}
