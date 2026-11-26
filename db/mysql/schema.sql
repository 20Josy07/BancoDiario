-- ============================================================
-- SCHEMA: Banco Diario - Base de datos P2P Lending
-- MySQL 8.0+ compatible
-- ============================================================

-- ============================================
-- BD USUARIOS Y KYC (ms-usuarios-kyc)
-- ============================================
CREATE DATABASE IF NOT EXISTS bd_usuario CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE bd_usuario;

CREATE TABLE bd_usuario (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    correo VARCHAR(150) NOT NULL UNIQUE,
    hash_clave VARCHAR(255) NOT NULL,
    telefono VARCHAR(30),
    documento VARCHAR(50),
    kyc ENUM('Pendiente', 'Aprobado', 'Rechazado') DEFAULT 'Pendiente',
    rol ENUM('SOLICITANTE', 'PRESTAMISTA', 'ADMINISTRADOR') NOT NULL,
    saldo_disponible DECIMAL(15,2) DEFAULT 0.00,
    creado TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_correo (correo),
    INDEX idx_rol (rol)
) ENGINE=InnoDB;

CREATE TABLE bd_kyc (
    id INT AUTO_INCREMENT PRIMARY KEY,
    id_usuario INT NOT NULL,
    id_administrador INT NOT NULL,
    estado ENUM('Aprobado', 'Rechazado') NOT NULL,
    fecha TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (id_usuario) REFERENCES bd_usuario(id)
) ENGINE=InnoDB;

CREATE TABLE bd_token_reset (
    token VARCHAR(100) PRIMARY KEY,
    correo VARCHAR(150) NOT NULL,
    expira TIMESTAMP NOT NULL,
    intentos INT DEFAULT 0,
    INDEX idx_correo (correo)
) ENGINE=InnoDB;

-- ============================================
-- BD PRESTAMOS Y PAGOS (ms-prestamos-pagos)
-- ============================================
CREATE DATABASE IF NOT EXISTS bd_prestamo CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE bd_prestamo;

CREATE TABLE bd_prestamos (
    id INT AUTO_INCREMENT PRIMARY KEY,
    solicitante INT NOT NULL,
    monto DECIMAL(15,2) NOT NULL,
    meses INT NOT NULL,
    estado ENUM('PENDIENTE', 'APROBADO', 'RECHAZADO', 'PENDIENTE_FONDEO', 'FINANCIADA', 'ACTIVO', 'EN_MORA', 'PAGADO') DEFAULT 'PENDIENTE',
    riesgo ENUM('Sin evaluar', 'Bajo', 'Medio', 'Alto') DEFAULT 'Sin evaluar',
    motivo TEXT,
    fondeado DECIMAL(15,2) DEFAULT 0.00,
    tasa DECIMAL(5,2) DEFAULT 2.00,
    generado TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (solicitante) REFERENCES bd_usuario.bd_usuario(id)
) ENGINE=InnoDB;

CREATE TABLE bd_garantias (
    prestamo INT PRIMARY KEY,
    descripcion TEXT,
    valor DECIMAL(15,2),
    soporte VARCHAR(255),
    FOREIGN KEY (prestamo) REFERENCES bd_prestamos(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE bd_cuotas (
    prestamo INT NOT NULL,
    numero INT NOT NULL,
    fecha DATE,
    monto DECIMAL(15,2),
    abonado DECIMAL(15,2) DEFAULT 0.00,
    PRIMARY KEY (prestamo, numero),
    FOREIGN KEY (prestamo) REFERENCES bd_prestamos(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE bd_pagos (
    id INT AUTO_INCREMENT PRIMARY KEY,
    prestamo INT NOT NULL,
    cuota INT NOT NULL,
    solicitante INT NOT NULL,
    monto DECIMAL(15,2),
    fecha TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (prestamo) REFERENCES bd_prestamos(id)
) ENGINE=InnoDB;

CREATE TABLE bd_financiamientos (
    id INT AUTO_INCREMENT PRIMARY KEY,
    prestamo INT NOT NULL,
    prestamista INT NOT NULL,
    monto DECIMAL(15,2),
    FOREIGN KEY (prestamo) REFERENCES bd_prestamos(id),
    FOREIGN KEY (prestamista) REFERENCES bd_usuario.bd_usuario(id)
) ENGINE=InnoDB;

CREATE TABLE bd_acuerdos (
    prestamo INT PRIMARY KEY,
    texto TEXT,
    generado TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    aceptado TIMESTAMP NULL,
    ip_origen VARCHAR(45),
    FOREIGN KEY (prestamo) REFERENCES bd_prestamos(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ============================================
-- PARAMETROS DEL SISTEMA
-- ============================================
CREATE DATABASE IF NOT EXISTS bd_config CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE bd_config;

CREATE TABLE parametros (
    clave VARCHAR(50) PRIMARY KEY,
    valor DECIMAL(15,2)
) ENGINE=InnoDB;