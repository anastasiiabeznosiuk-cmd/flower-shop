package com.ua.flower.shop.repository;

import com.ua.flower.shop.domain.CategoryStats;
import com.ua.flower.shop.domain.Flower;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Контракт сховища квітів: що вміє «комора».
 * Сервіс залежить лише від цього інтерфейсу, тому реалізацію (пам'ять або PostgreSQL)
 * можна замінити, не чіпаючи сервіс і контролер (інверсія залежностей, DIP).
 */
public interface FlowerRepository {

    List<Flower> findAll();

    List<Flower> findByCategory(String category);

    /**
     * Одна сторінка квітів. Фільтри необов'язкові (null — не фільтрувати):
     * category — точна категорія (без урахування регістру), name — частина назви.
     * Номер сторінки, розмір і сортування — у pageable.
     */
    Page<Flower> findPage(String category, String name, Pageable pageable);

    Optional<Flower> findById(Long id);

    Flower save(Flower flower);

    /** Повертає true, якщо квітку видалено, і false, якщо такої не було. */
    boolean deleteById(Long id);

    /** Видаляє всі квіти (потрібно тестам для «чистого старту»). */
    void deleteAll();

    /** Статистика за категоріями (у БД — VIEW flower_category_stats). */
    List<CategoryStats> categoryStats();

    /** Сума цін квітів категорії (у БД — функція flowers_total_price). */
    BigDecimal totalPriceByCategory(String category);
}
