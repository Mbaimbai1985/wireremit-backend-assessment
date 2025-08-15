-- Users table for authentication
CREATE TABLE IF NOT EXISTS users (
                                     id BIGINT AUTO_INCREMENT PRIMARY KEY,
                                     username VARCHAR(50) UNIQUE NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(20) DEFAULT 'USER',
    enabled BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    email_verified BOOLEAN DEFAULT FALSE,
    email_verification_token VARCHAR(255),
    email_verification_expires_at TIMESTAMP,
    password_reset_token VARCHAR(255),
    password_reset_expires_at TIMESTAMP
    );

-- Forex rates table for storing aggregated rates
CREATE TABLE IF NOT EXISTS forex_rates (
                                           id BIGINT AUTO_INCREMENT PRIMARY KEY,
                                           currency_pair VARCHAR(10) NOT NULL,
    rate DECIMAL(19,6) NOT NULL,
    average_rate DECIMAL(19,6) NOT NULL,
    markup_rate DECIMAL(19,6) NOT NULL,
    timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    source_rates TEXT
    );

-- Create indexes separately (H2-compatible)
CREATE INDEX IF NOT EXISTS idx_currency_pair_timestamp ON forex_rates (currency_pair, timestamp);
CREATE INDEX IF NOT EXISTS idx_timestamp ON forex_rates (timestamp);

-- Add comments for documentation
COMMENT ON TABLE users IS 'User accounts for authentication and authorization';
COMMENT ON TABLE forex_rates IS 'Aggregated forex rates from multiple sources with markup applied';
