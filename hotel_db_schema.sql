-- hotel_db_schema.sql
-- Create the hotel_db database and reservation_table for HotelReservationSystem.java

CREATE DATABASE IF NOT EXISTS hotel_db;
USE hotel_db;

CREATE TABLE IF NOT EXISTS reservation_table (
    reservation_id INT AUTO_INCREMENT PRIMARY KEY,
    guest_name VARCHAR(100) NOT NULL,
    room_number INT NOT NULL,
    contact_number VARCHAR(50),
    reservation_date DATETIME DEFAULT CURRENT_TIMESTAMP
);
