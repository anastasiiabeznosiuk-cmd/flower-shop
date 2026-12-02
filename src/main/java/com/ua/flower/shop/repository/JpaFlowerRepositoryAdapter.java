package com.ua.flower.shop.repository;

import com.ua.flower.shop.domain.CategoryStats;
import com.ua.flower.shop.domain.Flower;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Адаптер: реалізує наш доменний FlowerRepository, передаючи роботу Spring Data JPA.
 * Сервіс і контролер залежать від інтерфейсу FlowerRepository, тому перехід на PostgreSQL
 * їх не торкнувся — змінилася лише реалізація сховища (інверсія залежностей, DIP).
 *
 * @Primary — якщо реалізацій FlowerRepository кілька, Spring впроваджує саме цю.
 * @Profile("!inmemory") — у профілі inmemory адаптер вимикається, і працює сховище в пам'яті.
 */
@Repository
@Primary
@Profile("!inmemory")
public class JpaFlowerRepositoryAdapter implements FlowerRepository {

    private final FlowerJpaRepository jpa;

    public JpaFlowerRepositoryAdapter(FlowerJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<Flower> findAll() {
        return jpa.findAll(Sort.by("id"));   // однаковий порядок, як і в пам'яті
    }

    @Override
    public List<Flower> findByCategory(String category) {
        return jpa.findByCategoryIgnoreCaseOrderByIdAsc(category);
    }

    @Override
    public Page<Flower> findPage(String category, String name, Pageable pageable) {
        // шаблони для SQL готуємо тут: категорія — у нижньому регістрі,
        // назва — з % навколо (LIKE '%текст%' = «містить текст»)
        String categoryValue = (category == null) ? null : category.toLowerCase();
        String namePattern = (name == null) ? null : "%" + name.toLowerCase() + "%";
        return jpa.search(categoryValue, namePattern, pageable);
    }

    @Override
    public Optional<Flower> findById(Long id) {
        return jpa.findById(id);
    }

    @Override
    public Flower save(Flower flower) {
        // id == null → INSERT (id видасть БД); id заданий → UPDATE наявного рядка
        return jpa.save(flower);
    }

    @Override
    public boolean deleteById(Long id) {
        if (!jpa.existsById(id)) {
            return false;   // такої квітки немає → сервіс поверне 404
        }
        jpa.deleteById(id);
        return true;
    }

    @Override
    public void deleteAll() {
        jpa.deleteAllInBatch();   // один DELETE FROM flowers
    }

    @Override
    public List<CategoryStats> categoryStats() {
        // кожен рядок VIEW — масив значень стовпців у порядку SELECT
        return jpa.categoryStatsRows().stream()
                .map(row -> new CategoryStats(
                        (String) row[0],
                        ((Number) row[1]).longValue(),
                        toBigDecimal(row[2]),
                        toBigDecimal(row[3]),
                        toBigDecimal(row[4])))
                .toList();
    }

    @Override
    public BigDecimal totalPriceByCategory(String category) {
        return jpa.totalPriceByCategory(category);
    }

    private static BigDecimal toBigDecimal(Object value) {
        return (value == null) ? null : new BigDecimal(value.toString());
    }
}
