-- ============================================================
-- SEMILLA: Datos de demostracion para Banco Diario
-- Ejecutar: mysql -u root -p < seed.sql
-- ============================================================

USE bd_usuario;

-- Usuarios de demo
INSERT INTO bd_usuario (nombre, correo, hash_clave, telefono, documento, kyc, rol, saldo_disponible) VALUES
('Administrador', 'admin@banco.test', '$2a$10$demo_hash_placeholder', '', '', 'Aprobado', 'ADMINISTRADOR', 0),
('Tania Demo', 'solicitante@banco.test', '$2a$10$demo_hash_placeholder', '3001234567', 'DEMO-001', 'Aprobado', 'SOLICITANTE', 0),
('Inversor Demo', 'prestamista@banco.test', '$2a$10$demo_hash_placeholder', '3009876543', 'DEMO-002', 'Aprobado', 'PRESTAMISTA', 5000000);

USE bd_config;

-- Parametros del sistema
INSERT INTO parametros (clave, valor) VALUES
('tasa', 2.00),
('maximo', 10000000.00);

USE bd_prestamo;