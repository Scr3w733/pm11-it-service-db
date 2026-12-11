-- Роли и права доступа
CREATE ROLE db_admin LOGIN PASSWORD 'Admin_123';
CREATE ROLE db_operator LOGIN PASSWORD 'Oper_123';
CREATE ROLE db_viewer LOGIN PASSWORD 'View_123';

GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO db_admin;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO db_admin;

GRANT SELECT ON departments, employees, equipment_categories, equipment,
      technicians, tickets, ticket_works, ticket_status_log, v_tickets_report TO db_operator;
GRANT INSERT, UPDATE ON tickets, ticket_works TO db_operator;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO db_operator;

GRANT SELECT ON departments, employees, equipment_categories, equipment,
      technicians, tickets, ticket_works, v_tickets_report TO db_viewer;
