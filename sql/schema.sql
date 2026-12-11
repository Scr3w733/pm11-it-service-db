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

CREATE OR REPLACE VIEW v_tickets_report AS
SELECT t.ticket_id, t.created_at, t.closed_at, t.status, t.priority,
       e.full_name AS employee_name, d.name AS department,
       eq.inventory_no, eq.model, tech.full_name AS technician_name,
       t.problem
FROM tickets t
JOIN employees e ON e.employee_id = t.employee_id
JOIN departments d ON d.department_id = e.department_id
JOIN equipment eq ON eq.equipment_id = t.equipment_id
LEFT JOIN technicians tech ON tech.technician_id = t.technician_id;
