package com.ua.flower.shop.service;

import com.ua.flower.shop.domain.Flower;
import com.ua.flower.shop.exception.FlowerNotFoundException;
import com.ua.flower.shop.exception.InvalidSortException;
import com.ua.flower.shop.repository.FlowerRepository;
import com.ua.flower.shop.service.mapper.FlowerMapper;
import com.ua.flower.shop.web.dto.CategoryStatsDto;
import com.ua.flower.shop.web.dto.CategoryTotalDto;
import com.ua.flower.shop.web.dto.FlowerCardDto;
import com.ua.flower.shop.web.dto.FlowerDetailDto;
import com.ua.flower.shop.web.dto.FlowerRequest;
import com.ua.flower.shop.web.dto.PageDto;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

/**
 * Реалізація сервісу: бізнес-логіка для читання, створення, оновлення й видалення квітів.
 * Транзакції (заняття 2.1): за замовчуванням методи лише читають (readOnly = true),
 * а методи, що змінюють дані, мають власну транзакцію на запис (@Transactional).
 */
@Service
@Transactional(readOnly = true)
public class FlowerServiceImpl implements FlowerService {

    /** Поля, за якими дозволено сортувати сторінку (?sort=поле,asc|desc). */
    static final Set<String> SORTABLE_FIELDS =
            Set.of("id", "name", "category", "color", "price", "stemsCount", "season");

    private final FlowerRepository repository;
    private final FlowerMapper mapper;

    public FlowerServiceImpl(FlowerRepository repository, FlowerMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public List<FlowerCardDto> findAll(String category) {
        List<Flower> flowers = (category == null || category.isBlank())
                ? repository.findAll()
                : repository.findByCategory(category);
        return flowers.stream().map(mapper::toCard).toList();
    }

    @Override
    public PageDto<FlowerCardDto> findPage(String category, String name, Pageable pageable) {
        for (Sort.Order order : pageable.getSort()) {
            if (!SORTABLE_FIELDS.contains(order.getProperty())) {
                throw new InvalidSortException(order.getProperty(), SORTABLE_FIELDS);   // → 400
            }
        }
        // id як останній ключ сортування: при однакових цінах порядок стабільний,
        // і записи не «перескакують» між сторінками
        Sort sort = pageable.getSort();
        if (sort.getOrderFor("id") == null) {
            sort = sort.and(Sort.by("id"));
        }
        Pageable stable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);

        return PageDto.from(repository.findPage(blankToNull(category), blankToNull(name), stable)
                .map(mapper::toCard));
    }

    @Override
    public FlowerDetailDto findById(Long id) {
        Flower flower = repository.findById(id)
                .orElseThrow(() -> new FlowerNotFoundException(id));
        return mapper.toDetail(flower);
    }

    @Override
    @Transactional
    public FlowerDetailDto create(FlowerRequest request) {
        Flower flower = mapper.toDomain(request);
        flower.setId(null); // id призначає сервер (сховище)
        return mapper.toDetail(repository.save(flower));
    }

    @Override
    @Transactional
    public FlowerDetailDto update(Long id, FlowerRequest request) {
        if (repository.findById(id).isEmpty()) {
            throw new FlowerNotFoundException(id); // 404
        }
        Flower flower = mapper.toDomain(request);
        flower.setId(id); // id беремо з адреси запиту
        return mapper.toDetail(repository.save(flower));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (repository.deleteById(id)) {
            return; // видалили → контролер поверне 204
        }
        throw new FlowerNotFoundException(id); // такої квітки не було → 404
    }

    @Override
    public List<CategoryStatsDto> categoryStats() {
        return repository.categoryStats().stream()
                .map(s -> new CategoryStatsDto(s.category(), s.flowersCount(),
                        s.minPrice(), s.maxPrice(), s.avgPrice()))
                .toList();
    }

    @Override
    public CategoryTotalDto totalPrice(String category) {
        return new CategoryTotalDto(category, repository.totalPriceByCategory(category));
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
