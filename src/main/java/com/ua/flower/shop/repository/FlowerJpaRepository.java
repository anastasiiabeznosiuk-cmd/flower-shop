package com.ua.flower.shop.repository;

import com.ua.flower.shop.domain.Flower;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * Репозиторій Spring Data JPA. Реалізацію пише сам Spring Data:
 * findAll, findById, save, deleteById, count… ми лише оголошуємо інтерфейс.
 */
public interface FlowerJpaRepository extends JpaRepository<Flower, Long> {

    /**
     * Derived query: SQL будується за назвою методу —
     * WHERE LOWER(category) = LOWER(?) ORDER BY id.
     */
    List<Flower> findByCategoryIgnoreCaseOrderByIdAsc(String category);

    /**
     * JPQL-запит (@Query) з необов'язковими фільтрами: якщо параметр null — умова не діє.
     * Spring Data сам додає ORDER BY і LIMIT/OFFSET із Pageable
     * та окремий COUNT-запит для totalElements.
     */
    @Query("""
            SELECT f FROM Flower f
            WHERE (:category IS NULL OR LOWER(f.category) = CAST(:category AS string))
              AND (:namePattern IS NULL OR LOWER(f.name) LIKE CAST(:namePattern AS string))
            """)
    Page<Flower> search(@Param("category") String category,
                        @Param("namePattern") String namePattern,
                        Pageable pageable);

    /** Нативний SQL-запит до VIEW flower_category_stats. */
    @Query(value = """
            SELECT category, flowers_count, min_price, max_price, avg_price
            FROM flower_category_stats
            ORDER BY category
            """, nativeQuery = true)
    List<Object[]> categoryStatsRows();

    /** Виклик збереженої функції PostgreSQL flowers_total_price. */
    @Query(value = "SELECT flowers_total_price(:category)", nativeQuery = true)
    BigDecimal totalPriceByCategory(@Param("category") String category);
}
