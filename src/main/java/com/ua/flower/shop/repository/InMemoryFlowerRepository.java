package com.ua.flower.shop.repository;

import com.ua.flower.shop.domain.CategoryStats;
import com.ua.flower.shop.domain.Flower;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Реалізація сховища в пам'яті: квіти лежать у Map, поки працює програма.
 * З заняття 2.1 вона вмикається лише в профілі inmemory; за замовчуванням працює PostgreSQL.
 */
@Repository
@Profile("inmemory")
public class InMemoryFlowerRepository implements FlowerRepository {

    private final Map<Long, Flower> storage = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong(0);

    /** Поля, за якими можна сортувати сторінку в пам'яті. */
    private static final Map<String, Comparator<Flower>> SORT_COMPARATORS = Map.of(
            "id", by(Flower::getId),
            "name", by(Flower::getName),
            "category", by(Flower::getCategory),
            "color", by(Flower::getColor),
            "price", by(Flower::getPrice),
            "stemsCount", by(Flower::getStemsCount),
            "season", by(Flower::getSeason));

    @Override
    public List<Flower> findAll() {
        // сортуємо за id, щоб перелік завжди мав однаковий порядок
        return storage.values().stream()
                .sorted(Comparator.comparing(Flower::getId))
                .toList();
    }

    @Override
    public List<Flower> findByCategory(String category) {
        // фільтр без урахування регістру: "Букет" і "букет" — одне й те саме
        return storage.values().stream()
                .filter(f -> f.getCategory() != null && f.getCategory().equalsIgnoreCase(category))
                .sorted(Comparator.comparing(Flower::getId))
                .toList();
    }

    @Override
    public Page<Flower> findPage(String category, String name, Pageable pageable) {
        List<Flower> matching = storage.values().stream()
                .filter(f -> category == null || category.equalsIgnoreCase(f.getCategory()))
                .filter(f -> name == null
                        || (f.getName() != null && f.getName().toLowerCase().contains(name.toLowerCase())))
                .sorted(comparatorFor(pageable.getSort()))
                .toList();
        // вирізаємо потрібну сторінку: з offset, не більше pageSize елементів
        int from = (int) Math.min(pageable.getOffset(), matching.size());
        int to = Math.min(from + pageable.getPageSize(), matching.size());
        return new PageImpl<>(matching.subList(from, to), pageable, matching.size());
    }

    @Override
    public Optional<Flower> findById(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public Flower save(Flower flower) {
        // нова квітка (id == null) отримує наступний номер; наявна — перезаписується
        if (flower.getId() == null) {
            flower.setId(sequence.incrementAndGet());
        }
        storage.put(flower.getId(), flower);
        return flower;
    }

    @Override
    public boolean deleteById(Long id) {
        return storage.remove(id) != null;
    }

    @Override
    public void deleteAll() {
        storage.clear();
    }

    @Override
    public List<CategoryStats> categoryStats() {
        // те саме, що рахує VIEW у PostgreSQL, але потоками Java
        return storage.values().stream()
                .collect(Collectors.groupingBy(Flower::getCategory, TreeMap::new, Collectors.toList()))
                .entrySet().stream()
                .map(entry -> {
                    List<BigDecimal> prices = entry.getValue().stream().map(Flower::getPrice).toList();
                    BigDecimal sum = prices.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
                    return new CategoryStats(entry.getKey(), prices.size(),
                            prices.stream().min(Comparator.naturalOrder()).orElse(BigDecimal.ZERO),
                            prices.stream().max(Comparator.naturalOrder()).orElse(BigDecimal.ZERO),
                            sum.divide(BigDecimal.valueOf(prices.size()), 2, RoundingMode.HALF_UP));
                })
                .toList();
    }

    @Override
    public BigDecimal totalPriceByCategory(String category) {
        // те саме, що функція flowers_total_price у PostgreSQL
        return storage.values().stream()
                .filter(f -> f.getCategory() != null && f.getCategory().equalsIgnoreCase(category))
                .map(Flower::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Компаратор за полями з Sort; наприкінці завжди id — щоб порядок був стабільним. */
    private static Comparator<Flower> comparatorFor(Sort sort) {
        Comparator<Flower> result = null;
        for (Sort.Order order : sort) {
            Comparator<Flower> byField = SORT_COMPARATORS.get(order.getProperty());
            if (byField == null) {
                continue;
            }
            if (order.isDescending()) {
                byField = byField.reversed();
            }
            result = (result == null) ? byField : result.thenComparing(byField);
        }
        Comparator<Flower> byId = SORT_COMPARATORS.get("id");
        return (result == null) ? byId : result.thenComparing(byId);
    }

    private static <U extends Comparable<? super U>> Comparator<Flower> by(Function<Flower, U> key) {
        return Comparator.comparing(key, Comparator.nullsLast(Comparator.naturalOrder()));
    }
}
