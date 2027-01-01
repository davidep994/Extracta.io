ALTER TABLE invoice_documents ADD COLUMN prompt_version VARCHAR(40);
ALTER TABLE invoice_documents ADD COLUMN model_name VARCHAR(120);
ALTER TABLE invoice_documents ADD COLUMN processed_at TIMESTAMP WITH TIME ZONE;
