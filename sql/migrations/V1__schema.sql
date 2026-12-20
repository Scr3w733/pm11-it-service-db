-- Схема БД: Учёт заявок на техническое обслуживание ИТ-оборудования
-- PostgreSQL 16

CREATE TABLE departments (
    department_id SERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE employees (
    employee_id SERIAL PRIMARY KEY,
    department_id INT NOT NULL REFERENCES departments(department_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    full_name VARCHAR(150) NOT NULL,
    phone VARCHAR(30),
    email VARCHAR(100)
);

CREATE TABLE equipment_categories (
    category_id SERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE equipment (
    equipment_id SERIAL PRIMARY KEY,
    category_id INT NOT NULL REFERENCES equipment_categories(category_id),
    inventory_no VARCHAR(50) NOT NULL UNIQUE,
    model VARCHAR(150) NOT NULL,
    serial_no VARCHAR(100),
    status VARCHAR(20) NOT NULL DEFAULT 'in_use'
        CHECK (status IN ('in_use','in_repair','written_off'))
);

CREATE TABLE technicians (
    technician_id SERIAL PRIMARY KEY,
    full_name VARCHAR(150) NOT NULL,
    phone VARCHAR(30),
    specialization VARCHAR(100)
);

CREATE TABLE tickets (
    ticket_id SERIAL PRIMARY KEY,
    equipment_id INT NOT NULL REFERENCES equipment(equipment_id),
    employee_id INT NOT NULL REFERENCES employees(employee_id),
    technician_id INT REFERENCES technicians(technician_id),
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    received_at TIMESTAMP NOT NULL DEFAULT NOW(),
    closed_at TIMESTAMP,
    status VARCHAR(20) NOT NULL DEFAULT 'new'
        CHECK (status IN ('new','in_progress','done','cancelled')),
    priority VARCHAR(10) NOT NULL DEFAULT 'medium'
        CHECK (priority IN ('low','medium','high')),
    problem TEXT NOT NULL
);

CREATE TABLE ticket_works (
    work_id SERIAL PRIMARY KEY,
    ticket_id INT NOT NULL REFERENCES tickets(ticket_id) ON DELETE CASCADE,
    work_date TIMESTAMP NOT NULL DEFAULT NOW(),
    description TEXT NOT NULL,
    hours_spent NUMERIC(5,2) NOT NULL CHECK (hours_spent > 0)
);

CREATE TABLE ticket_status_log (
    log_id SERIAL PRIMARY KEY,
    ticket_id INT NOT NULL REFERENCES tickets(ticket_id),
    old_status VARCHAR(20),
    new_status VARCHAR(20),
    changed_at TIMESTAMP NOT NULL DEFAULT NOW(),
    changed_by VARCHAR(100) DEFAULT CURRENT_USER
);

CREATE INDEX idx_tickets_status ON tickets(status);
CREATE INDEX idx_tickets_created_at ON tickets(created_at);
CREATE INDEX idx_tickets_received_at ON tickets(received_at);
CREATE INDEX idx_tickets_employee ON tickets(employee_id);
CREATE INDEX idx_tickets_equipment ON tickets(equipment_id);
CREATE INDEX idx_tickets_technician ON tickets(technician_id);
CREATE INDEX idx_equipment_inventory ON equipment(inventory_no);

CREATE OR REPLACE FUNCTION log_ticket_status()
RETURNS TRIGGER AS $$
BEGIN
    IF NEW.status IS DISTINCT FROM OLD.status THEN
        INSERT INTO ticket_status_log(ticket_id, old_status, new_status)
        VALUES (OLD.ticket_id, OLD.status, NEW.status);
        IF NEW.status IN ('done', 'cancelled') THEN
            NEW.closed_at := NOW();
        END IF;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_ticket_status_audit
BEFORE UPDATE ON tickets
FOR EACH ROW EXECUTE FUNCTION log_ticket_status();

-- Таблицы аудита и резервного копирования (добавлено на производственной практике)
CREATE TABLE IF NOT EXISTS audit_log (
    log_id SERIAL PRIMARY KEY,
    object_name VARCHAR(100) NOT NULL,
    operation VARCHAR(30) NOT NULL,
    changed_at TIMESTAMP NOT NULL DEFAULT NOW(),
    changed_by VARCHAR(100) DEFAULT CURRENT_USER
);

CREATE TABLE IF NOT EXISTS backup_log (
    backup_id SERIAL PRIMARY KEY,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    file_name VARCHAR(200) NOT NULL,
    size_mb NUMERIC(8,2),
    duration_sec NUMERIC(6,2),
    status VARCHAR(20) NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_tickets_received_at ON tickets(received_at);

-- Серверная отчётность
CREATE OR REPLACE FUNCTION fn_ticket_report(p_from DATE, p_to DATE)
RETURNS TABLE (
    ticket_id INT,
    created_at TIMESTAMP,
    department VARCHAR,
    technician VARCHAR,
    status VARCHAR,
    hours NUMERIC
) LANGUAGE plpgsql AS $$
BEGIN
    RETURN QUERY
    SELECT t.ticket_id,
           t.created_at,
           d.name,
           tech.full_name,
           t.status,
           COALESCE(SUM(w.hours_spent), 0)
    FROM tickets t
    JOIN employees e ON e.employee_id = t.employee_id
    JOIN departments d ON d.department_id = e.department_id
    LEFT JOIN technicians tech ON tech.technician_id = t.technician_id
    LEFT JOIN ticket_works w ON w.ticket_id = t.ticket_id
    WHERE t.created_at::DATE BETWEEN p_from AND p_to
    GROUP BY t.ticket_id, d.name, tech.full_name, t.status;
EXCEPTION WHEN OTHERS THEN
    RAISE NOTICE 'Ошибка fn_ticket_report: %', SQLERRM;
    RETURN;
END;
$$;

-- Дополнительные триггеры производственной практики
CREATE OR REPLACE FUNCTION trg_set_closed_fn() RETURNS TRIGGER AS $$
BEGIN
    IF NEW.status IN ('done', 'cancelled') AND NEW.closed_at IS NULL THEN
        NEW.closed_at := NOW();
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_ticket_set_closed ON tickets;
CREATE TRIGGER trg_ticket_set_closed
BEFORE UPDATE ON tickets
FOR EACH ROW EXECUTE FUNCTION trg_set_closed_fn();

CREATE OR REPLACE FUNCTION trg_forbid_delete_closed_fn() RETURNS TRIGGER AS $$
BEGIN
    IF OLD.status IN ('done', 'cancelled') THEN
        RAISE EXCEPTION 'Нельзя удалить закрытую заявку №%', OLD.ticket_id;
    END IF;
    RETURN OLD;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_forbid_delete_closed ON tickets;
CREATE TRIGGER trg_forbid_delete_closed
BEFORE DELETE ON tickets
FOR EACH ROW EXECUTE FUNCTION trg_forbid_delete_closed_fn();

CREATE OR REPLACE FUNCTION trg_audit_admin_fn() RETURNS TRIGGER AS $$
BEGIN
    INSERT INTO audit_log(object_name, operation, changed_by)
    VALUES (TG_TABLE_NAME, TG_OP, CURRENT_USER);
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_audit_admin_actions ON audit_log;
CREATE TRIGGER trg_audit_admin_actions
AFTER INSERT OR UPDATE ON audit_log
FOR EACH ROW EXECUTE FUNCTION trg_audit_admin_fn();

CREATE OR REPLACE VIEW v_tickets_report AS
SELECT t.ticket_id, t.created_at, t.received_at, t.closed_at, t.status, t.priority,
       e.full_name AS employee_name, d.name AS department,
       eq.inventory_no, eq.model, tech.full_name AS technician_name,
       t.problem
FROM tickets t
JOIN employees e ON e.employee_id = t.employee_id
JOIN departments d ON d.department_id = e.department_id
JOIN equipment eq ON eq.equipment_id = t.equipment_id
LEFT JOIN technicians tech ON tech.technician_id = t.technician_id;
