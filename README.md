# Сервисный центр — учёт заказов

Учебное приложение для курсовой работы. Стек: **Java 17 / Spring Boot 3.3 / PostgreSQL 16 / Thymeleaf**.

## Что умеет приложение

- **Дашборд (`/`)**: KPI (всего заказов, открытые, выручка, средний чек), 2 интерактивных на вид графика в SVG, таблица последних заказов.
- **Заказы (`/orders`)**: добавление, смена статуса, удаление, фильтр по статусу.
- **Клиенты (`/clients`)**: справочник клиентов, добавление и удаление (защита от удаления клиента с заказами).
- **Отчёты (`/reports`)**: 3 отчёта с фильтром по периоду и экспортом каждого в CSV (Excel, UTF-8 с BOM).
- При первом запуске автоматически загружаются 8 клиентов и 30 заказов за последние 6 месяцев (`DataInitializer`).

## Три отчёта

| № | Название | Содержимое |
|---|----------|------------|
| 1 | Реестр заказов за период | Все заказы с фильтром по дате и статусу + итоги: количество, выручка, средний чек |
| 2 | Выручка по категориям устройств | Группировка по категориям: заказы, выручка, доля %, средний чек |
| 3 | Загрузка мастеров и сроки ремонта | По мастеру: всего/в работе/выдано заказов, выручка, средний срок в днях |

## Два графика

| № | Тип | Название | Данные |
|---|-----|----------|--------|
| 1 | Столбчатая диаграмма | Динамика выручки по месяцам | Сумма неотменённых заказов за последние 6 месяцев |
| 2 | Кольцевая (donut) диаграмма | Структура выручки по категориям | Доля выручки каждой категории устройств |

Графики генерируются сервером в виде встроенного SVG (`ChartService`) — не требуют JavaScript и работают без интернета.

## Запуск

### Вариант А — быстро, без установки БД (профиль `dev`, H2 в памяти)

Требуется JDK 17+ и Maven 3.9+:

```powershell
mvn spring-boot:run
```

Откройте <http://localhost:8080>. Консоль H2: <http://localhost:8080/h2-console> (JDBC URL `jdbc:h2:mem:servicecenter`, пользователь `sa`, пароль пустой).

### Вариант Б — PostgreSQL (профиль `postgres`)

1. Установите PostgreSQL 16 и создайте БД:

```powershell
psql -U postgres -c "CREATE DATABASE service_center;"
```

2. Запустите приложение:

```powershell
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

Параметры подключения заданы в `src/main/resources/application-postgres.properties`
(`DB_USER` и `DB_PASSWORD` можно переопределить переменными окружения; по умолчанию `postgres` / `postgres`).
Также есть `docker-compose.yml` для поднятия PostgreSQL 16 в контейнере и `src/main/resources/db/schema.sql` со справочной схемой таблиц.

### Сборка JAR

```powershell
mvn clean package
java -jar target/service-center-1.0.0.jar --spring.profiles.active=postgres
```

### Запуск двойным кликом (Windows)

Файл `start.bat` в корне проекта запускает приложение в отдельном окне на `http://localhost:8080` с профилем PostgreSQL. Чтобы остановить — закройте это окно или нажмите `Ctrl+C`.

## Структура проекта

```text
src/main/java/ru/servicecenter/
├── ServiceCenterApplication.java
├── config/DataInitializer.java       # демо-данные
├── model/                            # Client, RepairOrder, DeviceCategory, OrderStatus
├── repository/                       # Spring Data JPA
├── service/                          # ReportService, ChartService, CsvExportService
└── web/                              # HomeController, OrderController, ClientController, ReportController
src/main/resources/
├── templates/                        # Thymeleaf: dashboard, orders, clients, reports, fragments
├── static/css/style.css
├── db/schema.sql
└── application*.properties
docs/Отчёт_по_курсовой_работе.md      # пояснительная записка
```

## Тесты

```powershell
mvn test
```

## Публикация на GitHub (когда репозиторий будет создан)

В папке проекта уже инициализирован локальный Git-репозиторий. После создания пустого репозитория на GitHub:

```powershell
git remote add origin https://github.com/<ваш-логин>/<имя-репозитория>.git
git push -u origin master
```
