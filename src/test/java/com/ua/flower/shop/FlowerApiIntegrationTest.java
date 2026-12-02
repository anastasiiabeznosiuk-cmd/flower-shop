package com.ua.flower.shop;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ua.flower.shop.domain.Flower;
import com.ua.flower.shop.repository.FlowerRepository;
import com.ua.flower.shop.web.dto.FlowerRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Наскрізний (end-to-end) інтеграційний тест.
 * @SpringBootTest (в AbstractIntegrationTest) піднімає весь застосунок зі справжніми бінами:
 * запит проходить контролер → сервіс → маппер → репозиторій → PostgreSQL.
 * База справжня: PostgreSQL у Docker-контейнері через Testcontainers.
 * Тести автономні: перед кожним таблиця очищується, і кожен тест сам створює свої дані.
 */
class FlowerApiIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private FlowerRepository repository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void clearState() {
        repository.deleteAll();   // чистий старт: стартові квіти з Liquibase тестам не заважають
    }

    @Test
    void getAll_returnsExactlyWhatTestCreated() throws Exception {
        givenFlower("Троянда", "букет");
        givenFlower("Гортензія", "у горщику");

        mockMvc.perform(get("/api/flowers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void filterByCategory_returnsOnlyMatching() throws Exception {
        givenFlower("Троянда", "букет");
        givenFlower("Гортензія", "у горщику");

        mockMvc.perform(get("/api/flowers").param("category", "букет"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Троянда"));
    }

    @Test
    void create_thenGetById_returnsCreatedFlower() throws Exception {
        long id = givenFlower("Півонії", "композиція");

        mockMvc.perform(get("/api/flowers/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Півонії"));
    }

    @Test
    void update_changesFlower() throws Exception {
        long id = givenFlower("Ромашки", "букет");
        FlowerRequest changed = new FlowerRequest("Ромашки", "букет", "білий", new BigDecimal("500.00"),
                25, "літо", "/photos/chamomile.jpg", "Збільшений букет");

        mockMvc.perform(put("/api/flowers/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(changed)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stemsCount").value(25));

        mockMvc.perform(get("/api/flowers/{id}", id))
                .andExpect(jsonPath("$.description").value("Збільшений букет"));
    }

    @Test
    void delete_thenGet_returns404() throws Exception {
        long id = givenFlower("Тюльпани", "букет");

        mockMvc.perform(delete("/api/flowers/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/flowers/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.details").isArray());
    }

    @Test
    void update_missingFlower_returns404() throws Exception {
        long id = givenFlower("Хризантеми", "букет");
        mockMvc.perform(delete("/api/flowers/{id}", id));   // тепер квітки з цим id точно немає

        mockMvc.perform(put("/api/flowers/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request("Хризантеми", "букет"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void create_invalidBody_returns400WithDetails() throws Exception {
        FlowerRequest invalid = new FlowerRequest("", "букет", null, new BigDecimal("-5"),
                null, null, null, null);

        mockMvc.perform(post("/api/flowers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details").isArray())
                .andExpect(jsonPath("$.details.length()").value(2));
    }

    @Test
    void create_storesRowInPostgresTable() throws Exception {
        long id = givenFlower("Лаванда", "у горщику");

        // перевіряємо напряму SQL-запитом: квітка справді лежить у таблиці flowers
        String name = jdbcTemplate.queryForObject(
                "SELECT name FROM flowers WHERE id = ?", String.class, id);
        assertThat(name).isEqualTo("Лаванда");
    }

    // ---- пагінація, сортування, фільтр (ПЗ 2.3) ----

    @Test
    void page_firstPage_returnsContentAndMetadata() throws Exception {
        givenFlowers(25);

        mockMvc.perform(get("/api/flowers/page").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(10))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(25))
                .andExpect(jsonPath("$.totalPages").value(3));
    }

    @Test
    void page_lastPage_returnsRemainder() throws Exception {
        givenFlowers(25);

        mockMvc.perform(get("/api/flowers/page").param("page", "2").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(5))
                .andExpect(jsonPath("$.page").value(2));
    }

    @Test
    void page_withoutParams_usesDefaults() throws Exception {
        givenFlowers(3);

        mockMvc.perform(get("/api/flowers/page"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.content.length()").value(3));
    }

    @Test
    void page_sortByPriceDesc_returnsMostExpensiveFirst() throws Exception {
        givenFlower("Дешева", "букет", "300.00");
        givenFlower("Дорога", "букет", "3000.00");
        givenFlower("Середня", "букет", "1000.00");

        mockMvc.perform(get("/api/flowers/page").param("sort", "price,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Дорога"))
                .andExpect(jsonPath("$.content[1].name").value("Середня"))
                .andExpect(jsonPath("$.content[2].name").value("Дешева"));
    }

    @Test
    void page_filterByCategoryAndName_returnsOnlyMatching() throws Exception {
        givenFlower("Троянди червоні", "букет", "1500.00");
        givenFlower("Троянди білі", "композиція", "1700.00");
        givenFlower("Тюльпани", "букет", "800.00");

        mockMvc.perform(get("/api/flowers/page").param("category", "букет").param("name", "червон"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Троянди червоні"));
    }

    @Test
    void page_unknownSortField_returns400() throws Exception {
        mockMvc.perform(get("/api/flowers/page").param("sort", "abc,asc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details").isArray());
    }

    // ---- VIEW і збережена функція ----

    @Test
    void categoryStats_readsView() throws Exception {
        givenFlower("Троянди", "букет", "1000.00");
        givenFlower("Тюльпани", "букет", "500.00");
        givenFlower("Орхідея", "у горщику", "1600.00");

        mockMvc.perform(get("/api/flowers/stats/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].category").value("букет"))
                .andExpect(jsonPath("$[0].flowersCount").value(2))
                .andExpect(jsonPath("$[0].minPrice").value(500.00))
                .andExpect(jsonPath("$[0].maxPrice").value(1000.00))
                .andExpect(jsonPath("$[0].avgPrice").value(750.00));
    }

    @Test
    void totalPrice_callsStoredFunction() throws Exception {
        givenFlower("Троянди", "букет", "1000.00");
        givenFlower("Тюльпани", "букет", "500.00");
        givenFlower("Орхідея", "у горщику", "1600.00");

        mockMvc.perform(get("/api/flowers/stats/total-price").param("category", "букет"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("букет"))
                .andExpect(jsonPath("$.totalPrice").value(1500.00));
    }

    // ---- допоміжні методи ----

    /** Додає n квітів напряму через репозиторій (швидше, ніж n POST-запитів). */
    private void givenFlowers(int n) {
        for (int i = 1; i <= n; i++) {
            repository.save(new Flower(null, "Квітка " + i, "букет", "білий",
                    new BigDecimal("100.00").add(BigDecimal.valueOf(i)), 5, "літо",
                    "/photos/test.jpg", "Тестова квітка " + i));
        }
    }

    /** Створює квітку із заданою ціною через API (POST). */
    private void givenFlower(String name, String category, String price) throws Exception {
        FlowerRequest body = new FlowerRequest(name, category, "білий", new BigDecimal(price),
                11, "літо", "/photos/test.jpg", "Тестова квітка");
        mockMvc.perform(post("/api/flowers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated());
    }


    /** Створює квітку через API (POST) і повертає її справжній id. */
    private long givenFlower(String name, String category) throws Exception {
        String response = mockMvc.perform(post("/api/flowers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request(name, category))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readTree(response).get("id").asLong();
    }

    private FlowerRequest request(String name, String category) {
        return new FlowerRequest(name, category, "білий", new BigDecimal("450.00"),
                21, "літо", "/photos/test.jpg", "Тестова квітка");
    }
}
