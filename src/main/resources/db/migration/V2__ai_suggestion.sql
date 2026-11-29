-- AI предложение за диагностика, записано към поръчката
ALTER TABLE repair_order ADD COLUMN ai_suggestion TEXT;
ALTER TABLE repair_order ADD COLUMN ai_suggested_at TIMESTAMP;
