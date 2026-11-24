# flower-shop — інтернет-магазин квітів (backend)

Навчальний проєкт з дисципліни «Розробка застосунків на Spring Boot».
Лише backend (REST API), без інтерфейсу.

**Стек:** Java 21, Spring Boot 3.4, Maven. Дані зберігаються в пам'яті (без бази даних).

## Структура

| Шар | Пакет | Що містить |
|-----|-------|------------|
| domain | `domain` | модель `Flower` (без анотацій Spring) |
| repository | `repository` | інтерфейс `FlowerRepository` і реалізація в пам'яті |
| service | `service` | інтерфейс `FlowerService`, `FlowerServiceImpl`, маппер `FlowerMapper` |
| web | `web` | `FlowerController`, DTO |
| config | `config` | `FlowerSeeder` — 5 стартових квітів |

## Ендпоінти

| Метод | Шлях | Код |
|-------|------|-----|
| GET | `/api/flowers` (необов'язково `?category=букет`) | 200 |
| GET | `/api/flowers/{id}` | 200 / 404 |
| POST | `/api/flowers` | 201 |
| PUT | `/api/flowers/{id}` | 200 / 404 |
| DELETE | `/api/flowers/{id}` | 204 / 404 |

Приклади запитів — у файлі [requests.md](requests.md).

## Запуск

```bash
./mvnw spring-boot:run
```

Сервер працює на `http://localhost:8080`.

## Тести

Тести побудовані за пірамідою тестування: найбільше швидких модульних тестів, менше інтеграційних.

| Рівень | Клас | Інструменти | Що перевіряє |
|--------|------|-------------|--------------|
| Unit (модульний) | `FlowerServiceImplTest` | JUnit 5, Mockito (репозиторій — заглушка) | логіку сервісу в ізоляції |
| Unit (модульний) | `FlowerMapperTest` | JUnit 5 | перетворення між `Flower` і DTO |
| Integration — зріз веб-шару | `FlowerControllerTest` | `@WebMvcTest`, `MockMvc`, `@MockBean`, `jsonPath` | адреси, коди відповіді, JSON |
| Integration — наскрізний | `FlowerApiIntegrationTest` | `@SpringBootTest`, `@AutoConfigureMockMvc` | усі шари разом зі справжніми бінами |

### Автономність інтеграційних тестів

- Перед кожним тестом сховище очищується: `@BeforeEach` → `repository.deleteAll()`.
- Кожен тест сам створює свої дані через API (`givenFlower(...)`) і бере справжній id із відповіді.
- Тест перевіряє лише те, що сам створив, тому не залежить від стартових даних і від інших тестів.

### Запуск тестів

```bash
./mvnw test
```

З випадковим порядком методів (перевірка автономності):

```bash
./mvnw test '-Djunit.jupiter.testmethod.order.default=org.junit.jupiter.api.MethodOrderer$Random'
```

Очікувано: `BUILD SUCCESS`, `Failures: 0, Errors: 0`.
