package com.ua.flower.shop.config;

import com.ua.flower.shop.domain.Flower;
import com.ua.flower.shop.repository.FlowerRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Сидер для профілю inmemory: під час запуску додає у сховище в пам'яті початкові квіти.
 * У PostgreSQL стартові квіти додає Liquibase (002-seed-flowers.yaml, 003-seed-more-flowers.yaml),
 * тому за замовчуванням цей клас не працює.
 */
@Component
@Profile("inmemory")
public class FlowerSeeder implements ApplicationRunner {

    private final FlowerRepository repository;

    public FlowerSeeder(FlowerRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!repository.findAll().isEmpty()) {
            return;   // у базі вже є квіти — нічого не додаємо
        }
        repository.save(new Flower(null, "Троянда Red Naomi", "букет", "червоний",
                new BigDecimal("1850.00"), 25, "цілий рік", "/photos/red-naomi.jpg",
                "Класичний букет із 25 насичено-червоних троянд з великим бутоном. Стоїть у вазі до 10 днів."));

        repository.save(new Flower(null, "Тюльпани Strong Gold", "букет", "жовтий",
                new BigDecimal("950.00"), 31, "весна", "/photos/strong-gold.jpg",
                "Яскравий весняний букет із 31 жовтого тюльпана. Чудовий подарунок на 8 Березня."));

        repository.save(new Flower(null, "Півонії Sarah Bernhardt", "композиція", "ніжно-рожевий",
                new BigDecimal("2400.00"), 15, "травень–червень", "/photos/sarah-bernhardt.jpg",
                "Пишні ароматні півонії в капелюшній коробці. Розкриваються за 2–3 дні."));

        repository.save(new Flower(null, "Хризантеми кущові", "букет", "білий",
                new BigDecimal("700.00"), 9, "осінь", "/photos/chrysanthemum-white.jpg",
                "Невибагливий осінній букет: на кожному стеблі кілька суцвіть. Дуже довго стоїть."));

        repository.save(new Flower(null, "Гортензія Magical", "у горщику", "блакитний",
                new BigDecimal("1300.00"), 5, "літо", "/photos/hydrangea-magical.jpg",
                "Гортензія в керамічному горщику. Любить багато води та розсіяне світло."));
    }
}
