package com.ua.flower.shop.web.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Власний DTO сторінки: вміст + метадані. Повертаємо його, а не Page зі Spring,
 * щоб формат JSON був стабільним і не залежав від внутрішніх класів Spring Data.
 *
 * @param content       елементи поточної сторінки
 * @param page          номер сторінки (з нуля)
 * @param size          розмір сторінки
 * @param totalElements скільки всього записів
 * @param totalPages    скільки всього сторінок
 */
public record PageDto<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <T> PageDto<T> from(Page<T> page) {
        return new PageDto<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
