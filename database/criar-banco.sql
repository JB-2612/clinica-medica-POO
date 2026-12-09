







CREATE DATABASE IF NOT EXISTS clinica_medica CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS clinica_medica_teste CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'clinica'@'localhost' IDENTIFIED BY 'clinica123';
CREATE USER IF NOT EXISTS 'clinica'@'%' IDENTIFIED BY 'clinica123';

GRANT ALL PRIVILEGES ON clinica_medica.*       TO 'clinica'@'localhost';
GRANT ALL PRIVILEGES ON clinica_medica_teste.* TO 'clinica'@'localhost';
GRANT ALL PRIVILEGES ON clinica_medica.*       TO 'clinica'@'%';
GRANT ALL PRIVILEGES ON clinica_medica_teste.* TO 'clinica'@'%';
FLUSH PRIVILEGES;
