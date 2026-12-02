package com.ua.flower.shop.domain;

import java.math.BigDecimal;

/**
 * Статистика квітів однієї категорії: скільки їх і які ціни.
 * У PostgreSQL її рахує VIEW flower_category_stats.
 */
public record CategoryStats(String category, long flowersCount,
                            BigDecimal minPrice, BigDecimal maxPrice, BigDecimal avgPrice) {
}
