-- V2: добавляем момент регистрации заявки без потери данных
ALTER TABLE tickets ADD COLUMN IF NOT EXISTS received_at TIMESTAMP DEFAULT NOW();
UPDATE tickets SET received_at = created_at WHERE received_at IS NULL;
ALTER TABLE tickets ALTER COLUMN received_at SET NOT NULL;
CREATE INDEX IF NOT EXISTS idx_tickets_received_at ON tickets(received_at);
