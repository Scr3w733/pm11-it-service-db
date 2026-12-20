# ИС «Учёт заявок ИТ-обслуживания»

Проект по ПМ.11 «Разработка, администрирование и защита баз данных», вариант 2.
На учебной практике был создан прототип (ER-модель, SQL-скрипты, клиент Java/Swing/JDBC).
На производственной практике прототип доработан: добавлены серверная отчётность, аудит,
журнал резервного копирования, миграции, разграничение прав, интерфейс MS Access и доказательства проверок.

## Стек

- PostgreSQL 16 (демонстрационный кластер PostgreSQL 16.16)
- Java 17+, Swing, JDBC (`PreparedStatement`)
- MS Access 365 через ODBC-источник `IT_Service_PG`
- pgAdmin 4, postgres.new, dbdiagram.io

## Структура

- `sql/schema.sql` — актуальная схема: таблицы, индексы, представления, функция, триггеры
- `sql/seed.sql` — тестовые данные
- `sql/roles.sql` — роли и права доступа
- `sql/migrations/` — версионированные миграции V1–V3
- `src/app/` — исходный код Java (Swing, JDBC)
- `docs/access/ITService.accdb` — база MS Access со связанными таблицами, формами и отчётом
- `docs/evidence/` — реальные логи backup/restore/SSL и скриншоты интерфейса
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

- URL: `jdbc:postgresql://localhost:5432/it_service_db` (для демонстрационного кластера используется порт 55433)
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

Готовая база `docs/access/ITService.accdb` создана в MS Access 365. В Windows используется
пользовательский ODBC-источник PostgreSQL Unicode(x64):

- имя DSN: `IT_Service_PG`
- сервер: `127.0.0.1`
- порт: `55433`
- база: `it_service_db`
- пользователь: `postgres` (только для демонстрации; в штатном режиме — `db_operator`/`db_admin`)

Реально созданные объекты:

- связанные таблицы `link_departments`, `link_employees`, `link_equipment_categories`,
  `link_equipment`, `link_technicians`, `link_tickets`, `link_ticket_works`,
  `link_ticket_status_log`, `link_audit_log`, `link_backup_log`;
- формы `frmMain` (главная) и `frmTicket` (`RecordSource = link_tickets`);
- отчёт `rptTickets` (`RecordSource = link_tickets`).

Представление `v_tickets_report` через ODBC подключить не удалось, поэтому отчёт использует
`link_tickets`. Макросы и роли в Access не реализованы: разграничение прав выполняется
ролями PostgreSQL из `sql/roles.sql`.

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

## Доказательства выполнения операций

Локальный кластер PostgreSQL 16.16 использовался для проверки резервного копирования,
восстановления и защищённого соединения. Файлы, включённые в отчёт по производственной
практике, находятся в каталоге `docs/evidence/`:

- `backup_query.txt`, `backup_log.png` — реальная запись `backup_log` после `pg_dump`;
- `backup_list.txt` — вывод `pg_restore --list` (версия дампа 16.16, 123 записи TOC);
- `restore_run.txt`, `restore_verify.txt`, `restore_check.png` — восстановление в
  `it_service_db_restore`: 10 базовых таблиц и 8 заявок;
- `pg_hba_ssl.txt`, `pg_hba.png` — фрагмент `pg_hba.conf`, `SHOW ssl` и `pg_stat_ssl`
  при `sslmode=require` (TLSv1.3);
- `odbc.png`, `access_main.png`, `access_ticket.png`, `access_report.png` — реальные
  скриншоты подключения, форм и отчёта MS Access.
