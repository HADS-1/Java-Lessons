-- create_hotel_db_user.sql
-- Run as root on the MariaDB server to create the app user and grant access.

CREATE USER IF NOT EXISTS 'hotel'@'localhost' IDENTIFIED BY 'secret';
GRANT ALL PRIVILEGES ON hotel_db.* TO 'hotel'@'localhost';
FLUSH PRIVILEGES;
