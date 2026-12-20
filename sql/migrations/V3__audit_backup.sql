-- V3: журналы аудита и резервного копирования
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

REVOKE ALL ON audit_log, backup_log FROM db_operator, db_viewer;
GRANT SELECT ON audit_log, backup_log TO db_admin;
