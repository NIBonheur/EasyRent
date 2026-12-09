DROP DATABASE IF EXISTS easyrent_db;
CREATE DATABASE easyrent_db;
USE easyrent_db;

CREATE TABLE users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    phone VARCHAR(30) NOT NULL,
    password VARCHAR(100) NOT NULL,
    subscribed BOOLEAN DEFAULT FALSE
);

CREATE TABLE listings (
    id INT AUTO_INCREMENT PRIMARY KEY,
    owner_id INT NOT NULL,
    title VARCHAR(150) NOT NULL,
    category VARCHAR(50) NOT NULL,
    monthly_price_rwf DOUBLE NOT NULL,
    general_location VARCHAR(150) NOT NULL,
    description TEXT,
    image_path VARCHAR(255) DEFAULT NULL,
    owner_name VARCHAR(100) NOT NULL,
    owner_phone VARCHAR(30) NOT NULL,
    exact_address VARCHAR(200) NOT NULL,
    availability_status VARCHAR(30) NOT NULL DEFAULT 'AVAILABLE', -- 'AVAILABLE' or 'CONCURRED'
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE subscription_payments (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    payer_phone VARCHAR(30) NOT NULL,
    payment_channel VARCHAR(50) NOT NULL,
    transaction_ref VARCHAR(100) NOT NULL,
    amount DOUBLE NOT NULL DEFAULT 500.0,
    bank_account VARCHAR(50) NOT NULL DEFAULT '2001161010016071',
    status VARCHAR(30) NOT NULL DEFAULT 'SETTLED_TO_NCBA',
    paid_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);