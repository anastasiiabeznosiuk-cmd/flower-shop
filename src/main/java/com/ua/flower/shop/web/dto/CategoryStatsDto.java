package com.ua.flower.shop.web.dto;

import java.math.BigDecimal;

/**
 * Вихідний DTO: статистика однієї категорії (дані з VIEW flower_category_stats).
 */
public record CategoryStatsDto(String category, long flowersCount,
                               BigDecimal minPrice, BigDecimal maxPrice, BigDecimal avgPrice) {
}
