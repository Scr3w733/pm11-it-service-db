# ИС «Учёт заявок ИТ-обслуживания»

Учебный проект по ПМ.11 «Разработка, администрирование и защита баз данных» (вариант 2).

## Стек
- PostgreSQL 16
- Java (JDK 17+, Swing, JDBC)
- pgAdmin 4

## Структура
- `sql/schema.sql` — создание таблиц, индексов, представлений, триггеров
- `sql/seed.sql` — тестовые данные
- `sql/roles.sql` — роли и права доступа
- `src/app/` — исходный код Java (Swing)
- `out/` — скомпилированные классы

## Запуск

### Вариант 1. Windows (быстро)
Запустить `run.bat` (требуется установленный JDK).

### Вариант 2. Вручную
1. Создать БД и выполнить скрипты:
```bash
psql -U postgres -c "CREATE DATABASE it_service_db;"
psql -U postgres -d it_service_db -f sql/schema.sql
psql -U postgres -d it_service_db -f sql/seed.sql
psql -U postgres -d it_service_db -f sql/roles.sql
```

2. Настроить подключение в `src/app/Database.java` (URL/USER/PASSWORD).

3. Скомпилировать и запустить:
```bash
javac -encoding UTF-8 -d out src/app/*.java
java -cp out app.Main
```

> Примечание: если PostgreSQL недоступен, приложение запускается в демо-режиме со встроенными тестовыми данными (для демонстрации интерфейса). Сохранение/добавление заявок в демо-режиме работает в пределах текущего сеанса.

## Роли
- `db_admin` — полный доступ
- `db_operator` — работа с заявками и отчётами
- `db_viewer` — только просмотр
