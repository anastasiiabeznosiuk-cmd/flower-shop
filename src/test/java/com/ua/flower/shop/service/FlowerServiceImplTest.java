package com.ua.flower.shop.service;

import com.ua.flower.shop.domain.Flower;
import com.ua.flower.shop.exception.FlowerNotFoundException;
import com.ua.flower.shop.exception.InvalidSortException;
import com.ua.flower.shop.repository.FlowerRepository;
import com.ua.flower.shop.service.mapper.FlowerMapper;
import com.ua.flower.shop.web.dto.FlowerCardDto;
import com.ua.flower.shop.web.dto.FlowerDetailDto;
import com.ua.flower.shop.web.dto.FlowerRequest;
import com.ua.flower.shop.web.dto.PageDto;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Модульний (unit) тест сервісу.
 * Spring не запускається: сервіс збираємо вручну через конструктор.
 * Репозиторій — mock-об'єкт (заглушка) Mockito, маппер — справжній.
 */
class FlowerServiceImplTest {

    private final FlowerRepository repository = mock(FlowerRepository.class);
    private final FlowerMapper mapper = new FlowerMapper();
    private final FlowerService service = new FlowerServiceImpl(repository, mapper);

    @Test
    void findById_returnsFlower() {
        when(repository.findById(1L)).thenReturn(Optional.of(rose(1L)));

        FlowerDetailDto result = service.findById(1L);

        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.name()).isEqualTo("Троянда Red Naomi");
    }

    @Test
    void findById_throwsWhenNotFound() {
        when(repository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(999L))
                .isInstanceOf(FlowerNotFoundException.class)
                .hasMessage("Квітку з id=999 не знайдено");
    }

    @Test
    void findAll_withoutCategory_returnsAllFlowers() {
        when(repository.findAll()).thenReturn(List.of(rose(1L), rose(2L)));

        List<FlowerCardDto> result = service.findAll(null);

        assertThat(result).hasSize(2);
        verify(repository, never()).findByCategory(any());
    }

    @Test
    void findAll_withCategory_usesFilter() {
        when(repository.findByCategory("букет")).thenReturn(List.of(rose(1L)));

        List<FlowerCardDto> result = service.findAll("букет");

        assertThat(result).hasSize(1);
        verify(repository).findByCategory("букет");
        verify(repository, never()).findAll();
    }

    @Test
    void findPage_mapsPageToDtoWithMetadata() {
        when(repository.findPage(isNull(), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(rose(1L), rose(2L)), PageRequest.of(0, 2), 7));

        // порожні фільтри ("  ", "") сервіс перетворює на null — «не фільтрувати»
        PageDto<FlowerCardDto> result = service.findPage("  ", "", PageRequest.of(0, 2, Sort.by("price")));

        assertThat(result.content()).hasSize(2);
        assertThat(result.page()).isEqualTo(0);
        assertThat(result.size()).isEqualTo(2);
        assertThat(result.totalElements()).isEqualTo(7);
        assertThat(result.totalPages()).isEqualTo(4);
    }

    @Test
    void findPage_addsIdAsLastSortKey() {
        when(repository.findPage(eq("букет"), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);

        service.findPage("букет", null, PageRequest.of(1, 5, Sort.by(Sort.Direction.DESC, "price")));

        verify(repository).findPage(eq("букет"), isNull(), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isEqualTo(1);
        assertThat(captor.getValue().getPageSize()).isEqualTo(5);
        assertThat(captor.getValue().getSort())
                .isEqualTo(Sort.by(Sort.Direction.DESC, "price").and(Sort.by("id")));
    }

    @Test
    void findPage_unknownSortField_throwsAndDoesNotQuery() {
        assertThatThrownBy(() -> service.findPage(null, null, PageRequest.of(0, 5, Sort.by("abc"))))
                .isInstanceOf(InvalidSortException.class);
        verify(repository, never()).findPage(any(), any(), any());
    }

    @Test
    void create_savesFlowerAndReturnsItWithNewId() {
        // заглушка поводиться як справжнє сховище: призначає id і повертає квітку
        when(repository.save(any(Flower.class))).thenAnswer(invocation -> {
            Flower saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        FlowerDetailDto result = service.create(request());

        assertThat(result.id()).isEqualTo(10L);
        assertThat(result.name()).isEqualTo("Ромашки польові");
    }

    @Test
    void update_throwsWhenNotFound_andDoesNotSave() {
        when(repository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(999L, request()))
                .isInstanceOf(FlowerNotFoundException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void delete_removesExistingFlower() {
        when(repository.deleteById(1L)).thenReturn(true);

        service.delete(1L);

        verify(repository).deleteById(1L);
    }

    @Test
    void delete_throwsWhenNothingDeleted() {
        when(repository.deleteById(999L)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(999L))
                .isInstanceOf(FlowerNotFoundException.class);
    }

    // ---- допоміжні методи: тестові дані ----

    private Flower rose(Long id) {
        return new Flower(id, "Троянда Red Naomi", "букет", "червоний", new BigDecimal("1850.00"),
                25, "цілий рік", "/photos/red-naomi.jpg", "Класичний букет троянд.");
    }

    private FlowerRequest request() {
        return new FlowerRequest("Ромашки польові", "букет", "білий", new BigDecimal("450.00"),
                21, "літо", "/photos/chamomile.jpg", "Легкий літній букет.");
    }
}
