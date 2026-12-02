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
| web | `web` | `FlowerController`, `GlobalExceptionHandler`, DTO |
| config | `config` | `FlowerSeeder` — 5 стартових квітів |

## Ендпоінти

| Метод | Шлях | Код |
|-------|------|-----|
| GET | `/api/flowers` (необов'язково `?category=букет`) | 200 |
| GET | `/api/flowers/{id}` | 200 / 404 |
| POST | `/api/flowers` | 201 / 400 |
| PUT | `/api/flowers/{id}` | 200 / 404 / 400 |
| DELETE | `/api/flowers/{id}` | 204 / 404 |

Приклади запитів — у файлі [requests.md](requests.md).

## Запуск

```bash
./mvnw spring-boot:run
```

Сервер працює на `http://localhost:8080`.

## Обробка помилок

Усі помилки обробляє `GlobalExceptionHandler` (`@RestControllerAdvice`) і повертає один формат — `ErrorResponse`:

```json
{"status":404,"error":"Not Found","message":"Квітку з id=999 не знайдено","details":[]}
```

```json
{"status":400,"error":"Bad Request","message":"Дані запиту не пройшли перевірку",
 "details":["name: Назва не може бути порожньою","price: Ціна має бути більшою за нуль"]}
```

Правила валідації вхідного DTO `FlowerRequest`: `name` і `category` — `@NotBlank`; `price` — `@NotNull` і `@Positive`; `stemsCount` — `@Positive`.

## Тести

Тести побудовані за пірамідою тестування: найбільше швидких модульних тестів, менше інтеграційних.

| Рівень | Клас | Інструменти | Що перевіряє |
|--------|------|-------------|--------------|
| Unit (модульний) | `FlowerServiceImplTest` | JUnit 5, Mockito (репозиторій — заглушка) | логіку сервісу в ізоляції |
| Unit (модульний) | `FlowerMapperTest` | JUnit 5 | перетворення між `Flower` і DTO |
| Integration — зріз веб-шару | `FlowerControllerTest` | `@WebMvcTest`, `MockMvc`, `@MockBean`, `jsonPath` | адреси, коди відповіді, JSON, валідацію, формат помилок |
| Integration — наскрізний | `FlowerApiIntegrationTest` | `@SpringBootTest`, `@AutoConfigureMockMvc` | усі шари разом зі справжніми бінами |

### Покриті сценарії

**Сервіс (`FlowerServiceImplTest`):**
- `findById` повертає квітку, якщо вона є;
- `findById` кидає `FlowerNotFoundException`, якщо квітки немає;
- `findAll` без категорії повертає всі квіти, з категорією — викликає фільтр;
- `create` зберігає квітку і повертає її з новим id;
- `update` неіснуючої квітки кидає виняток і нічого не зберігає;
- `delete` видаляє наявну квітку і кидає виняток, якщо видаляти нічого.

**Маппер (`FlowerMapperTest`):** `toDomain` не встановлює id; `toCard` і `toDetail` копіюють поля.

**Контролер (`FlowerControllerTest`):**
- `GET /api/flowers` → 200 і список; параметр `category` передається в сервіс;
- `GET /api/flowers/1` → 200; `GET /api/flowers/999` → **404** зі структурованим тілом (`status`, `error`, `message`, порожній `details`);
- `POST` → 201; `POST` з порожньою назвою і від'ємною ціною → **400**, `details` — масив із 2 проблем, сервіс не викликається;
- `PUT` → 200; `PUT` неіснуючої квітки → **404**; `PUT` з некоректним тілом → **400**;
- `DELETE` → 204; `DELETE` неіснуючої квітки → **404**.

**Наскрізний (`FlowerApiIntegrationTest`):** створення, читання, фільтр, оновлення, видалення (після нього `GET` → 404), `PUT` неіснуючої квітки → 404, некоректне тіло → 400.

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

## Звіт про покриття тестами (практична 1.5)

### Матриця покриття

| Сценарій | Тип тесту | Тести | Очікуваний результат |
|----------|-----------|-------|----------------------|
| findAll → список | unit + integration | `findAll_withoutCategory_returnsAllFlowers`, `findAll_withCategory_usesFilter`, `list_returnsFlowers`, `getAll_returnsExactlyWhatTestCreated` | 200, масив |
| findById існуючий | unit + integration | `findById_returnsFlower`, `getOne_returnsFlowerDetail` | 200, деталі |
| findById неіснуючий | unit + integration | `findById_throwsWhenNotFound`, `getOne_returns404WhenMissing` | 404 + тіло помилки |
| create | unit + integration | `create_savesFlowerAndReturnsItWithNewId`, `create_returns201` | 201 |
| create невалідний | integration | `create_returns400WhenBodyInvalid`, `create_invalidBody_returns400WithDetails` | 400 + перелік проблем |
| update | unit + integration | `update_throwsWhenNotFound_andDoesNotSave`, `update_returns200`, `update_returns404WhenMissing`, `update_returns400WhenBodyInvalid` | 200 / 404 / 400 |
| delete | unit + integration | `delete_removesExistingFlower`, `delete_throwsWhenNothingDeleted`, `delete_returns204`, `delete_returns404WhenMissing` | 204 / 404 |

### Що не покрито і чому

- **Успішне оновлення в модульному тесті сервісу.** Модульно перевірено лише гілку «не знайдено». Успішне оновлення перевіряє наскрізний тест `update_changesFlower`, бо логіка проста: перевірка існування і `save`.
- **Маппер у тесті сервісу не замокано.** `FlowerMapper` простий і без залежностей, тому в `FlowerServiceImplTest` взято справжній (завдання це дозволяє). Окремо маппер покрито `FlowerMapperTest`.
- **Синтаксично зламаний JSON і нечисловий id (`/api/flowers/abc`).** Такі запити повертають 400 стандартним обробником Spring. Завдання вимагало обробки 404 і 400 валідації, тому окремих обробників і тестів для них немає.
- **Сидер `FlowerSeeder`.** Окремо не тестується: він лише наповнює демо-дані, а в наскрізних тестах сховище очищується перед кожним тестом.
- **База даних.** У модулі 1 дані зберігаються в пам'яті; тести з реальною БД з'являться в модулі 2.
- **Нефункціональні тести** (навантаження, безпека, швидкодія) — поза межами завдання.

## Модуль 2: PostgreSQL, Liquibase, пагінація (заняття 2.1–2.2, ПЗ 2.3)

Квіти зберігаються в **PostgreSQL** у Docker, схемою й стартовими даними керує **Liquibase**, перелік віддається **сторінками** з сортуванням і фільтром.

### Що змінилося

| Що | Де |
|----|----|
| PostgreSQL 16 у Docker | `docker-compose.yml` (`postgres:16-alpine`, том `flowershop-pgdata`) |
| JPA, драйвер PostgreSQL, Liquibase, Testcontainers | `pom.xml` |
| Адреса БД, `ddl-auto=validate`, changelog Liquibase | `application.properties` |
| `Flower` — JPA-сутність (`@Entity`, `@Table`, `@Id`, `@GeneratedValue(IDENTITY)`, `@Column`) | `domain/Flower.java` |
| Репозиторій Spring Data: derived query, `@Query` (JPQL), нативні запити до VIEW і функції | `repository/FlowerJpaRepository.java` |
| Адаптер `@Primary`, що реалізує наш `FlowerRepository` | `repository/JpaFlowerRepositoryAdapter.java` |
| Сховище в пам'яті й сидер — лише в профілі `inmemory` | `InMemoryFlowerRepository.java`, `FlowerSeeder.java` |
| Міграції Liquibase | `src/main/resources/db/changelog/` |
| Сторінка з метаданими | `web/dto/PageDto.java`, `GET /api/flowers/page` |
| Статистика з VIEW і сума з функції | `GET /api/flowers/stats/categories`, `GET /api/flowers/stats/total-price` |

**Інверсія залежностей (DIP).** Сервіс і контролер залежать від інтерфейсу `FlowerRepository`, а не від реалізації. Щоб перейти з пам'яті на PostgreSQL, додано нову реалізацію `JpaFlowerRepositoryAdapter` (позначена `@Primary`), а стара `InMemoryFlowerRepository` працює лише в профілі `inmemory`. Сервіс і контролер для цього не змінювалися.

### Liquibase

```
db/changelog/db.changelog-master.yaml        головний файл, підключає решту по черзі
db/changelog/changes/001-create-flowers.yaml     таблиця flowers (createTable)
db/changelog/changes/002-seed-flowers.yaml       12 стартових квітів (insert)
db/changelog/changes/003-seed-more-flowers.yaml  ще 8 квітів — разом 20
db/changelog/changes/004-view-and-function.yaml  VIEW flower_category_stats і функція flowers_total_price
```

- `spring.jpa.hibernate.ddl-auto=validate`: Hibernate нічого не створює, лише перевіряє, що таблиця відповідає класу `Flower`. Схему повністю веде Liquibase, тож чиста БД сама створюється й наповнюється під час старту.
- Liquibase записує кожен виконаний changeSet у таблицю `DATABASECHANGELOG` разом із контрольною сумою (MD5).
- **Що буде, якщо змінити вже застосований changeSet?** На наступному старті Liquibase порахує нову контрольну суму, побачить, що вона не збігається з записаною, і зупинить запуск застосунку з помилкою `ValidationFailedException` (`checksum ... was ... but is now ...`). Тому вже застосовані changeSet-и не змінюємо: нові дані чи зміни — лише новим changeSet-ом (так додано `003-seed-more-flowers`).

### Пагінація, сортування, фільтр

`GET /api/flowers/page?page=0&size=5&sort=price,desc&category=букет&name=троянд`

| Параметр | Значення | За замовчуванням |
|----------|----------|------------------|
| `page` | номер сторінки з нуля | 0 |
| `size` | скільки записів на сторінці | 20 |
| `sort` | `поле,asc` або `поле,desc`; можна кілька: `sort=category,asc&sort=price,desc` | `id` |
| `category` | точна категорія (без урахування регістру) | без фільтра |
| `name` | частина назви | без фільтра |

Spring сам збирає з `page`, `size`, `sort` об'єкт `Pageable`, а репозиторій повертає `Page<Flower>`: вміст сторінки + загальна кількість записів (окремий `COUNT`-запит). Назовні віддається власний `PageDto`:

```json
{ "content": [ ... ], "page": 0, "size": 5, "totalElements": 20, "totalPages": 4 }
```

- Сортувати можна за `id`, `name`, `category`, `color`, `price`, `stemsCount`, `season`; інше поле → 400 з переліком дозволених.
- До сортування завжди додається `id` останнім ключем, щоб при однакових цінах записи не «перескакували» між сторінками.
- Фільтр — JPQL-запит `@Query` з необов'язковими параметрами (`:category IS NULL OR ...`). Старий `GET /api/flowers?category=` працює через derived query `findByCategoryIgnoreCaseOrderByIdAsc` (SQL будується за назвою методу).
- `Page` vs `Slice`: `Page` знає загальну кількість записів і сторінок (робить додатковий `COUNT`), `Slice` знає лише, чи є наступна сторінка, — дешевше, але без `totalElements`.

### VIEW і збережена функція

- `flower_category_stats` (VIEW) — кількість, мінімальна, максимальна й середня ціна за кожною категорією. Застосунок читає його нативним запитом: `GET /api/flowers/stats/categories`.
- `flowers_total_price(category)` (функція) — сума цін квітів категорії. Виклик: `SELECT flowers_total_price(:category)`, ендпоінт `GET /api/flowers/stats/total-price?category=букет`.

Навіщо: VIEW зберігає складний запит у БД під одним іменем (його можна читати як таблицю), функція — повторно використовувану логіку на боці БД. З JPA обидва викликаються через `@Query(..., nativeQuery = true)`.

### Запуск

Потрібні Java 21 і запущений Docker.

```bash
docker compose up -d          # підняти PostgreSQL
./mvnw spring-boot:run        # запустити застосунок (Liquibase сам створить таблицю й дані)
```

Перевірити рядки в БД:

```bash
docker compose exec postgres psql -U flowershop -d flowershop -c "SELECT id, name, category, price FROM flowers ORDER BY id;"
```

Сховище в пам'яті (БД не потрібна): `./mvnw spring-boot:run -Dspring-boot.run.profiles=inmemory`.

### Тести проти справжнього PostgreSQL (Testcontainers)

```bash
./mvnw test
```

- `AbstractIntegrationTest` — один спільний контейнер `postgres:16-alpine` на всі інтеграційні тести; `@DynamicPropertySource` передає його адресу, логін і пароль застосунку. Liquibase створює в ньому схему так само, як у робочій БД.
- `FlowerApiIntegrationTest` — CRUD, пагінація (25 записів, `size=10` → 10 у `content`, `totalElements=25`), сортування, фільтр, VIEW і функція. Перед кожним тестом таблиця очищується, кожен тест створює свої дані.
- `LiquibaseMigrationIntegrationTest` — усі changeSet-и виконано, таблиця, VIEW і функція існують.
- Модульні тести (`FlowerServiceImplTest`, Mockito) і `@WebMvcTest` БД не потребують.
- Ryuk вимкнено в `pom.xml` (як на занятті, для Rancher Desktop): при звичайному завершенні тестів контейнер усе одно зупиняється.
- Testcontainers 1.21.4: Docker Engine 29 відхиляє старіші версії, тому версію задано в `pom.xml`.
