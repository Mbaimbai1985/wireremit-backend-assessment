-- Initial data for Forex Rate Aggregator (H2 compatible)

-- Insert default admin user if not exists (password: admin123)
INSERT INTO users (username, email, password, role, enabled, created_at, updated_at)
SELECT 'admin', 'admin@wiremit.com', '$2a$10$xn3LI/AjqicFYZFruBbHh.HSxuWcfA9gWuO7lA3QHwGMLnTp6Y6Fq', 'ADMIN', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
    WHERE NOT EXISTS (SELECT 1 FROM users WHERE username='admin');

-- Insert default test user if not exists (password: user123)
INSERT INTO users (username, email, password, role, enabled, created_at, updated_at)
SELECT 'testuser', 'user@wiremit.com', '$2a$10$E/Y8QRPKT4L8pT7xRx/J7ua5j7JlC8ShN8Vgf4j5lGlJ5rXoYgG/m', 'USER', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
    WHERE NOT EXISTS (SELECT 1 FROM users WHERE username='testuser');