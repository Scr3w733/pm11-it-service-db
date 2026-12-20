# ИС «Учёт заявок ИТ-обслуживания»

Проект по ПМ.11 «Разработка, администрирование и защита баз данных», вариант 2.
На учебной практике был создан прототип (ER-модель, SQL-скрипты, клиент Java/Swing/JDBC).
На производственной практике прототип доработан: добавлены серверная отчётность, аудит,
журнал резервного копирования, миграции, разграничение прав и инструкции по эксплуатации.

## Стек

- PostgreSQL 16
- Java 17+, Swing, JDBC (`PreparedStatement`)
- MS Access через ODBC-источник `IT_Service_PG`
- pgAdmin 4, dbdiagram.io

## Структура

- `sql/schema.sql` — актуальная схема: таблицы, индексы, представления, функция, триггеры
- `sql/seed.sql` — тестовые данные
- `sql/roles.sql` — роли и права доступа
- `sql/migrations/` — версионированные миграции V1–V3
- `src/app/` — исходный код Java (Swing, JDBC)
- `backup.ps1` — ежедневное резервное копирование через `pg_dump`
- `restore.ps1` — тестовое восстановление в отдельную базу
- `out/` — скомпилированные классы

## Развёртывание базы

```bash
psql -U postgres -c "CREATE DATABASE it_service_db;"
psql -U postgres -d it_service_db -f sql/schema.sql
psql -U postgres -d it_service_db -f sql/seed.sql
psql -U postgres -d it_service_db -f sql/roles.sql
```

Для уже существующей базы применяются миграции по порядку:

```bash
psql -U postgres -d it_service_db -f sql/migrations/V2__add_received_at.sql
psql -U postgres -d it_service_db -f sql/migrations/V3__audit_backup.sql
```

## Подключение Java-клиента

Параметры подключения заданы в `src/app/Database.java`:

- URL: `jdbc:postgresql://localhost:5432/it_service_db`
- USER: `db_operator`
- PASSWORD: `Oper_123`

Права роли `db_operator` позволяют читать справочники и заявки, а также добавлять и
обновлять заявки и работы. Удаление заявок и доступ к журналам аудита запрещены.

Компиляция и запуск:

```bash
javac -encoding UTF-8 -d out src/app/*.java
java -cp out app.Main
```

Если PostgreSQL недоступен, приложение запускается в демо-режиме. В демо-режиме изменения
существуют только в текущем сеансе; при подключении к серверу кнопки «Сохранить»,
«Закрыть заявку» и «Добавить работу» выполняют реальные DML-запросы через `PreparedStatement`.

## Подключение MS Access

В Windows создайте системный ODBC-источник PostgreSQL Unicode:

- имя DSN: `IT_Service_PG`
- сервер: `localhost`
- порт: `5432`
- база: `it_service_db`
- пользователь: `db_operator`

После этого в MS Access подключите таблицы и представление `v_tickets_report` через
«Внешние данные → ODBC-база данных → Подключиться, указав источник данных».
 Формы и отчёты используют только связанные таблицы, данные не дублируются в локальный файл.

## Роли

- `db_admin` — полный доступ, чтение журналов `audit_log` и `backup_log`
- `db_operator` — работа с заявками и отчётами
- `db_viewer` — только просмотр справочников и отчётного представления

## Резервное копирование

Задание планировщика Windows (ежедневно в 20:00):

```cmd
schtasks /Create /TN "IT_Service_Backup" /TR "powershell -File C:\Scripts\backup.ps1" /SC DAILY /ST 20:00 /F
```

Проверка архива и тестовое восстановление:

```bash
pg_restore --list backup.dump
powershell -File restore.ps1 -BackupFile C:\Backups\it_service_21.12.2026.dump
```

Результаты каждого копирования записываются в таблицу `backup_log`.
