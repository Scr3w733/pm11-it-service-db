-- Тестовые данные
INSERT INTO departments(name) VALUES ('Бухгалтерия'),('Отдел продаж'),('ИТ-отдел'),('Кадры');

INSERT INTO employees(department_id, full_name, phone, email) VALUES
(1,'Кузнецова Е. П.','+7-900-100-11-22','kuznecova@example.com'),
(2,'Смирнов А. В.','+7-900-100-11-33','smirnov@example.com'),
(2,'Васильева М. А.','+7-900-100-11-44','vasileva@example.com'),
(3,'Петров С. Н.','+7-900-100-11-55','petrov@example.com'),
(4,'Орлов Д. И.','+7-900-100-11-66','orlov@example.com'),
(1,'Иванова О. С.','+7-900-100-11-77','ivanova@example.com'),
(3,'Соколов Н. Р.','+7-900-100-11-88','sokolov@example.com'),
(2,'Морозова Т. В.','+7-900-100-11-99','morozova@example.com');

INSERT INTO equipment_categories(name) VALUES ('ПК'),('Ноутбуки'),('Принтеры/МФУ'),('Мониторы'),('Периферия');

INSERT INTO equipment(category_id, inventory_no, model, serial_no, status) VALUES
(1,'INV-00102','Dell OptiPlex 3080','SN-D3080-102','in_use'),
(1,'INV-00111','Lenovo ThinkCentre M70','SN-LM70-111','in_use'),
(2,'INV-00119','HP ProBook 450','SN-HP450-119','in_use'),
(2,'INV-00123','Acer TravelMate P2','SN-AC23-123','in_use'),
(3,'INV-00107','Kyocera ECOSYS M2040','SN-KY2040-107','in_use'),
(3,'INV-00118','HP LaserJet Pro M404','SN-HP404-118','in_repair'),
(4,'INV-00125','Samsung 24" S24R350','SN-S24-125','in_repair'),
(5,'INV-00105','Logitech M185','SN-LM185-105','in_use');

INSERT INTO technicians(full_name, phone, specialization) VALUES
('Федоров И. С.','+7-900-200-22-11','Принтеры / МФУ'),
('Громов П. А.','+7-900-200-22-33','ПК / ноутбуки'),
('Белова К. Д.','+7-900-200-22-44','Сеть / периферия');

INSERT INTO tickets(equipment_id, employee_id, technician_id, created_at, closed_at, status, priority, problem) VALUES
(8,7,NULL,'2026-12-11 09:12:44',NULL,'cancelled','low','Запрос на замену мыши'),
(4,6,1,'2026-12-11 15:30:09','2026-12-11 18:30:00','done','medium','Переустановка ПО'),
(3,8,2,'2026-12-10 13:55:01','2026-12-10 17:10:00','done','high','Ноутбук не подключается к Wi-Fi'),
(2,4,2,'2026-12-12 11:03:20',NULL,'in_progress','medium','Не работает сетевой порт'),
(1,3,2,'2026-12-12 14:18:55','2026-12-12 17:00:00','done','high','Синий экран при запуске ОС'),
(5,5,1,'2026-12-13 09:47:03','2026-12-13 10:20:00','done','low','Замена картриджа'),
(6,1,1,'2026-12-13 16:05:41',NULL,'in_progress','medium','Ошибка при печати, замятие бумаги'),
(7,2,NULL,'2026-12-14 10:22:14',NULL,'new','high','Не включается монитор');

INSERT INTO ticket_works(ticket_id, work_date, description, hours_spent) VALUES
(2,'2026-12-11 15:45:00','Резервное копирование данных пользователя',0.5),
(2,'2026-12-11 16:30:00','Переустановка ПО, установка обновлений',2.0),
(5,'2026-12-12 14:40:00','Диагностика ОЗУ, проверка диска',1.5),
(5,'2026-12-12 16:10:00','Переустановка драйвера, проверка системы',1.0),
(7,'2026-12-13 16:20:00','Диагностика принтера, проверка лотка подачи бумаги',0.5),
(7,'2026-12-14 09:30:00','Очистка роликов захвата, тестовая печать',1.0);
