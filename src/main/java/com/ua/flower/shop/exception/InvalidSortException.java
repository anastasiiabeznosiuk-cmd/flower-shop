package com.ua.flower.shop.exception;

import java.util.Set;

/**
 * Виняток «некоректне поле сортування» (напр. ?sort=abc).
 * Код 400 і тіло відповіді формує GlobalExceptionHandler.
 */
public class InvalidSortException extends RuntimeException {

    private final Set<String> allowed;

    public InvalidSortException(String property, Set<String> allowed) {
        super("Не можна сортувати за полем «" + property + "»");
        this.allowed = allowed;
    }

    public Set<String> getAllowed() {
        return allowed;
    }
}
