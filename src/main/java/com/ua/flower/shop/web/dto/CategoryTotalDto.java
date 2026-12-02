package com.ua.flower.shop.web.dto;

import java.math.BigDecimal;

/**
 * Вихідний DTO: сума цін квітів категорії (результат функції flowers_total_price).
 */
public record CategoryTotalDto(String category, BigDecimal totalPrice) {
}
